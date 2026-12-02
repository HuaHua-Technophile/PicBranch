"""Export the five app-level designs to one offline HTML file. Requires Python 3.9+."""
import base64
import json
from pathlib import Path


def export():
    source = Path(__file__).resolve().parent
    doc = (source / "index.html").read_text(encoding="utf-8")
    assets = {p.stem: "data:image/webp;base64," + base64.b64encode(p.read_bytes()).decode("ascii")
              for p in sorted((source.parent / "photos").glob("*.webp"))}
    if len(assets) != 12:
        raise ValueError("Expected the 12 NASA review images")
    for name in ("styles.css", "../content.js", "views.js", "app.js"):
        body = (source / name).read_text(encoding="utf-8")
        if name.endswith(".css"):
            tag, inline = f'<link rel="stylesheet" href="{name}">', f"<style>{body}</style>"
        else:
            if name == "../content.js":
                body = "const embeddedPhotos=" + json.dumps(assets) + ";\n" + body
            tag, inline = f'<script src="{name}"></script>', f"<script>{body}</script>"
        if doc.count(tag) != 1:
            raise ValueError(f"Expected one asset reference: {name}")
        doc = doc.replace(tag, inline)
    target = source.parent.parent / "dist" / "PicBranch-1.2-global-designs.html"
    target.parent.mkdir(exist_ok=True)
    target.write_text(doc, encoding="utf-8")
    return target


if __name__ == "__main__":
    print(export())
