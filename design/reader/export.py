"""Export the single PicBranch prototype with all of its local sample images."""
from pathlib import Path
import base64
import json

def export():
    root = Path(__file__).resolve().parent
    html = (root / "index.html").read_text(encoding="utf-8")
    assets = {p.stem: "data:image/webp;base64," + base64.b64encode(p.read_bytes()).decode()
              for p in sorted((root.parent / "photos").glob("*.webp"))}
    for name in ("reader.css", "../content.js", "sample-info.js", "reader.js"):
        text=(root / name).read_text(encoding="utf-8")
        if name.endswith("css"):
            old='<link rel="stylesheet" href="reader.css">'
            new=f"<style>{text}</style>"
        else:
            if name=="../content.js":
                text="const embeddedPhotos="+json.dumps(assets)+";\n"+text
            old=f'<script src="{name}"></script>'
            new=f"<script>{text}</script>"
        if html.count(old)!=1:
            raise ValueError(f"Missing source {name}")
        html=html.replace(old,new)
    out=root.parents[1]/"dist"/"PicBranch-2.1-prototype.html"
    out.parent.mkdir(exist_ok=True)
    out.write_text(html,encoding="utf-8")
    return out

if __name__=="__main__": print(export())
