"""Export the local design review as one offline HTML file. Uses only the Python standard library."""
import base64
import json
from pathlib import Path


def export():
    source = Path(__file__).resolve().parent
    html = (source / "index.html").read_text(encoding="utf-8")
    images = {
        photo.stem: "data:image/webp;base64," + base64.b64encode(photo.read_bytes()).decode("ascii")
        for photo in sorted((source / "photos").glob("*.webp"))
    }
    for name in ("studio.css", "screens.css", "content.js", "screens.js", "grids.js", "prototype.js"):
        data = (source / name).read_text(encoding="utf-8")
        if name.endswith(".css"):
            tag = f'<link rel="stylesheet" href="{name}">'
            replacement = f"<style>{data}</style>"
        else:
            if name == "content.js":
                data = "const embeddedPhotos=" + json.dumps(images) + ";\n" + data
            tag = f'<script src="{name}"></script>'
            replacement = f"<script>{data}</script>"
        if html.count(tag) != 1:
            raise ValueError(f"Expected one reference to {name}")
        html = html.replace(tag, replacement)
    path = source.parent / "dist" / "PicBranch-1.1-designs.html"
    path.parent.mkdir(exist_ok=True)
    path.write_text(html, encoding="utf-8")
    print(path)


if __name__ == "__main__":
    export()
