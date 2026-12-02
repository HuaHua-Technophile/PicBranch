"""Loopback-only sample SMB2 share. Run with impacket and Pillow in a temp venv."""
import argparse
import logging
import os
import tempfile
from pathlib import Path

from PIL import Image, ImageDraw


def populate(root, count):
    paths = ["a/同名.jpg", "b/同名.jpg", "b/深/图.png"]
    paths += [f"b/深/组{i % 8}/照片{i:04}.jpg" for i in range(count)]
    for i, relative in enumerate(paths):
        path = root / relative
        path.parent.mkdir(parents=True, exist_ok=True)
        canvas = Image.new("RGB", (640, 480), ((i*47+48) % 256, (i*17+80) % 256, (i*31+130) % 256))
        draw = ImageDraw.Draw(canvas)
        draw.rectangle((60, 70, 260, 280), outline="white", width=8)
        draw.text((80, 110), f"PicBranch {i}", fill="white")
        canvas.save(path)
    (root / "ignore.txt").write_text("fixture", encoding="utf-8")


if __name__ == "__main__":
    from impacket.ntlm import compute_lmhash, compute_nthash
    from impacket import smb3structs
    from impacket.nt_errors import STATUS_END_OF_FILE
    from impacket.smbserver import SimpleSMBServer

    parser = argparse.ArgumentParser()
    parser.add_argument("--port", type=int, default=18445)
    parser.add_argument("--extra", type=int, default=189)
    config = parser.parse_args()
    root = Path(tempfile.gettempdir()) / "PicBranchTools" / "fixture"
    for name, extra in [("small", 0), ("album", config.extra)]:
        populate(root / name, extra)
    logging.disable(logging.CRITICAL)
    server = SimpleSMBServer(listenAddress="127.0.0.1", listenPort=config.port)
    server.addShare("GALLERY", str(root), readOnly="yes")
    server.addCredential("fixture", 0, compute_lmhash("local-fixture"), compute_nthash("local-fixture"))
    server.setSMB2Support(True)

    if os.name == "nt":
        import msvcrt

        def open_binary(connection, share, packet):
            commands, packets, status = original_create(connection, share, packet)
            if status == 0:
                opened = share.getConnectionData(connection)["OpenedFiles"]
                handle = opened[commands[0]["FileID"]]["FileHandle"]
                if handle >= 0:
                    # Windows CRT text mode treats a 0x1a inside a JPEG as EOF.
                    msvcrt.setmode(handle, os.O_BINARY)
            return commands, packets, status

        original_create = server.getServer().hookSmb2Command(smb3structs.SMB2_CREATE, open_binary)

    def read_response(connection, share, packet):
        commands, packets, status = original_read(connection, share, packet)
        # Impacket 0.13.1 emits a READ success body for EOF. MS-SMB2 2.2.2
        # requires an ERROR body for this status, as returned by Windows/Samba.
        if status == STATUS_END_OF_FILE:
            commands = [smb3structs.SMB2Error()]
        return commands, packets, status

    original_read = server.getServer().hookSmb2Command(smb3structs.SMB2_READ, read_response)
    server.start()
