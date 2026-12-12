"""One-use, loopback-only SMB deletion fixture. Shares exactly one newly generated/marked file."""
import argparse
import base64
import logging
import os
from pathlib import Path
import secrets
import socket
import sys
import tempfile
import threading
import time

sys.dont_write_bytecode = True
from fixture_device import parse_fixture_args, provision_fixture

PNG = "iVBORw0KGgoAAAANSUhEUgAAAAgAAAAGCAIAAABxZ0isAAAAHElEQVR4nGNU6jvDgA0wYRUlWmLdhRA4m5FkOwCU9wTVy8IrFgAAAABJRU5ErkJggg=="
PORT = 18447


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    args=parse_fixture_args(parser)
    from impacket.ntlm import compute_lmhash,compute_nthash
    from impacket.smbserver import SimpleSMBServer
    from impacket import smb3structs
    from impacket.nt_errors import STATUS_END_OF_FILE
    logging.disable(logging.CRITICAL)
    with socket.socket() as probe:
        probe.settimeout(.3)
        if probe.connect_ex(("127.0.0.1",PORT))==0:raise RuntimeError("The fixture port is already occupied")
    spec=Path(tempfile.gettempdir())/"PicBranchTools"/"delete-fixture-token"
    spec.parent.mkdir(exist_ok=True)
    run=secrets.token_hex(16)
    password=secrets.token_hex(24)
    with tempfile.TemporaryDirectory(prefix="PicBranch-delete-") as root:
        image=Path(root)/("probe-"+run+".png")
        image.write_bytes(base64.b64decode(PNG)+("PicBranch/disposable/"+run).encode("ascii"))
        server=SimpleSMBServer(listenAddress="127.0.0.1",listenPort=PORT)
        server.addShare("PB_DEL_"+run[:12],root,readOnly="no")
        server.addCredential("fixture",0,compute_lmhash(password),compute_nthash(password))
        server.setSMB2Support(True)
        if os.name=="nt":
            import msvcrt
            def binary(conn,srv,packet):
                commands,packets,status=original_create(conn,srv,packet)
                if status==0:
                    fid=commands[0]["FileID"]
                    h=srv.getConnectionData(conn)["OpenedFiles"][fid]["FileHandle"]
                    if h>=0:msvcrt.setmode(h,os.O_BINARY)
                return commands,packets,status
            original_create=server.getServer().hookSmb2Command(smb3structs.SMB2_CREATE,binary)
        def eof(conn,srv,packet):
            commands,packets,status=original_read(conn,srv,packet)
            return ([smb3structs.SMB2Error()] if status==STATUS_END_OF_FILE else commands),packets,status
        original_read=server.getServer().hookSmb2Command(smb3structs.SMB2_READ,eof)
        payload=(run+"\n"+password+"\n").encode("ascii")
        try:
            spec.write_bytes(payload)
            with provision_fixture(args,PORT,payload):
                serving=threading.Thread(target=server.start,daemon=True)
                serving.start()
                print("Disposable SMB fixture ready on 127.0.0.1:18447",flush=True)
                until=time.monotonic()+600
                while image.exists() and time.monotonic()<until:time.sleep(.05)
                if image.exists():raise RuntimeError("Disposable fixture timed out")
                time.sleep(10)  # Allow UI refresh and a verified, still-connected empty-directory listing.
                print("Confirmed deletion of the generated fixture file",flush=True)
        finally:
            if 'serving' in locals() and serving.is_alive():server.getServer().shutdown()
            server.stop()
            if spec.exists() and spec.read_bytes()==(run+"\n"+password+"\n").encode("ascii"):spec.unlink()


if __name__=="__main__":main()
