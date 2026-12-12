"""Bind disposable SMB test credentials to one verified PicBranch audit session."""
from contextlib import contextmanager
import hashlib
import re
import subprocess

PACKAGE = "dev.picbranch.audit"
RUNNER = f"instrumentation:{PACKAGE}.test/dev.picbranch.IsolatedRunner (target={PACKAGE})"
TOKENS = {18446: "smb-fixture-token", 18447: "delete-fixture-token"}


def parse_fixture_args(parser):
    parser.add_argument("--adb", help="Path to adb for optional Android provisioning")
    parser.add_argument("--serial", help="Verified device serial")
    parser.add_argument("--display-id", type=int, help="Logical display ID in this Escrcpy session's log")
    args = parser.parse_args()
    if any(value is not None for value in (args.adb, args.serial, args.display_id)):
        if not args.adb or not args.serial or not args.display_id or args.display_id < 1:
            parser.error("Android provisioning needs --adb, --serial and a positive --display-id together")
    return args


def _verify(adb, display_id):
    def shell(command):
        return subprocess.check_output([*adb, "shell", command], encoding="utf-8", timeout=10).splitlines()

    if RUNNER not in shell(f"pm list instrumentation {PACKAGE}"):
        raise RuntimeError("The isolated audit runner is not installed for the expected target")
    displays = [line.strip() for line in shell("cmd display get-displays")
                if re.match(r'\s*Display id \d+: DisplayInfo\{"scrcpy"', line)]
    if (display_id <= 0 or len(displays) != 1
            or not displays[0].startswith(f"Display id {display_id}: ")
            or not re.search(r"\btype VIRTUAL\b", displays[0])):
        raise RuntimeError("The specified scrcpy display is missing or ambiguous")


@contextmanager
def provision_fixture(args, port, payload):
    if not args.adb:
        yield
        return
    adb = [args.adb, "-s", args.serial]
    endpoint = f"tcp:{port}"
    path = "cache/" + TOKENS[port]
    _verify(adb, args.display_id)
    subprocess.run([*adb, "reverse", "--no-rebind", endpoint, endpoint], check=True, timeout=10)
    try:
        _verify(adb, args.display_id)
        # Do not overwrite an existing session's token. Never pass a password as an argument.
        write = f"run-as {PACKAGE} sh -c 'set -C; umask 077; cat > {path}'"
        subprocess.run([*adb, "shell", write], input=payload, check=True, timeout=10)
        try:
            yield
        finally:
            _verify(adb, args.display_id)
            digest = hashlib.sha256(payload).hexdigest()
            remove = (f"run-as {PACKAGE} sh -c 'test ! -e {path} || "
                      f"{{ set -- $(sha256sum {path}); test \"$1\" = {digest} && rm {path}; }}'")
            subprocess.run([*adb, "shell", remove], check=True, timeout=10)
    finally:
        subprocess.run([*adb, "reverse", "--remove", endpoint], check=True, timeout=10)
