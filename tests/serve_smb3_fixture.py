"""Run the read-only, loopback SMB 3 interoperability fixture. See docs/audit-a.md."""
import argparse
import importlib.util
from importlib.metadata import version
import os
from pathlib import Path
import secrets
import subprocess
import sys
import tempfile

sys.dont_write_bytecode = True
from serve_fixture import populate


def fixture_server(work):
    import scapy

    if version("scapy") != "2.7.0":
        raise RuntimeError("This fixture expects the PyPI release scapy==2.7.0")
    original = Path(scapy.__file__).parent / "layers" / "smbserver.py"
    source = original.read_text(encoding="utf-8")
    # MS-SMB2 3.3.5.4: include the signing capabilities response when the
    # matching request context was processed. Scope this to a temporary copy.
    marker = "                ]\n        else:\n            # SMB1"
    if source.count(marker) != 1:
        raise RuntimeError("Unexpected Scapy SMB negotiate implementation")
    replacement = (
        "                ]\n"
        "                if not any(ctx.ContextType == 8 for ctx in pkt.NegotiateContexts):\n"
        "                    resp.NegotiateContexts = resp.NegotiateContexts[:-1]\n"
        "        else:\n            # SMB1"
    )
    local_module = work / "smb3_conformant.py"
    local_module.write_text(source.replace(marker, replacement), encoding="utf-8")
    spec = importlib.util.spec_from_file_location("picbranch_smb3_fixture", local_module)
    module = importlib.util.module_from_spec(spec)
    sys.modules[spec.name] = module
    spec.loader.exec_module(module)
    return module


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--adb", help="Path to adb, to provision the Android test automatically")
    parser.add_argument("--serial", help="Target serial for adb")
    parser.add_argument("--prepare-only", action="store_true", help="Verify setup without starting the server")
    args = parser.parse_args()
    if bool(args.adb) != bool(args.serial):
        parser.error("--adb and --serial must be given together")
    with tempfile.TemporaryDirectory(prefix="PicBranch-SMB3-") as directory:
        work = Path(directory)
        os.environ["XDG_CONFIG_HOME"] = str(work / "config")
        os.environ["XDG_CACHE_HOME"] = str(work / "cache")
        server = fixture_server(work)
        from scapy.layers.ntlm import MD4le, NTLMSSP
        from scapy.layers.spnego import SPNEGOSSP

        share = work / "fixture"
        populate(share / "small", 0)
        populate(share / "album", 189)
        expected = {"a/同名.jpg", "b/同名.jpg", "b/深/图.png"}
        actual = {p.relative_to(share / "small").as_posix() for p in (share / "small").rglob("*")
                  if p.suffix.lower() in (".jpg", ".png")}
        if expected != actual:
            raise RuntimeError("Unexpected small fixture manifest")
        if args.prepare_only:
            print("SMB 3 fixture ready: 3 known images, 192 benchmark images")
            return

        secret = secrets.token_urlsafe(24)
        token_file = work / "smb-fixture-token"
        token_file.write_text(secret, encoding="ascii")
        adb = [args.adb, "-s", args.serial] if args.adb else []
        reverse_added = False
        try:
            if adb:
                subprocess.run(adb + ["reverse", "--no-rebind", "tcp:18446", "tcp:18446"], check=True)
                reverse_added = True
                subprocess.run(adb + ["shell", "run-as dev.picbranch sh -c 'cat > cache/smb-fixture-token'"],
                               input=secret.encode("ascii"), check=True)
            print(f"Read-only fixture: 127.0.0.1:18446/fixture; user=viewer; token file={token_file}", flush=True)
            server.SMB_Server.spawn(
                port=18446, local_ip="127.0.0.1", readonly=True, verb=False,
                shares=[server.SMBShare(name="fixture", path=str(share))],
                ssp=SPNEGOSSP([NTLMSSP(IDENTITIES={"viewer": MD4le(secret)})]),
                REQUIRE_SIGNATURE=True,
            )
        finally:
            if reverse_added:
                subprocess.run(adb + ["shell", "run-as dev.picbranch rm -f cache/smb-fixture-token"], check=False)
                subprocess.run(adb + ["reverse", "--remove", "tcp:18446"], check=False)


if __name__ == "__main__":
    main()
