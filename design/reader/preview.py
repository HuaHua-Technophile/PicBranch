"""Create the 2.1 review sheet from actual browser screenshots of the shipped HTML."""
import argparse
import io
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont
from playwright.sync_api import sync_playwright

from verify import Review, exporter


def font(size, bold=False):
    for path in (r"C:\Windows\Fonts\msyhbd.ttc" if bold else r"C:\Windows\Fonts\msyh.ttc",
                 "/System/Library/Fonts/PingFang.ttc",
                 "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc"):
        if Path(path).is_file():
            return ImageFont.truetype(path, size)
    raise RuntimeError("A Chinese UI font is required to render the overview")


def capture(chrome):
    uri = exporter.export().as_uri()
    def shot(locator):
        return Image.open(io.BytesIO(locator.screenshot())).convert("RGB")
    with sync_playwright() as pw:
        browser=pw.chromium.launch(executable_path=chrome,headless=True,args=["--disable-background-networking"])
        try:
            with browser.new_context(viewport={"width":378,"height":740},color_scheme="light",reduced_motion="reduce") as context:
                page=context.new_page();page.goto(uri);ui=Review(page);ui.settle()
                ui.album("earth");ui.folder("大陆");ui.folder("大陆/沙漠");ui.open("iss043e284951")
                page.reload();ui.settle()
                home=shot(page.locator(".home-screen"))
                ui.press("home-display");ui.setting("overlayText").check();ui.press("close");ui.settle()
                square=shot(page.locator(".home-screen"))
                ui.album("earth");ui.folder("大陆");ui.settle()
                grid=shot(page.locator(".explorer"));ids=ui.children()
                ui.layout("grid","list");ui.settle();assert ui.children()==ids
                listing=shot(page.locator(".explorer"))
                page.set_viewport_size({"width":820,"height":430});page.reload()
                ui.layout("home","locations");ui.settle();index=shot(page.locator(".source-groups"))
                ui.album("earth");ui.folder("夜景");ui.open("iss029e012564")
                before=ui.geometry();hidden=shot(page.locator(".viewer"));ui.press("hide")
                ui.press("read-tools");ui.setting("film").check();ui.setting("seek").check();ui.press("close")
                ui.settle();after=ui.geometry()
                assert before["canvas"]==after["canvas"] and before["image"]==after["image"]
                shown=shot(page.locator(".viewer"))
        finally:browser.close()

    paper="#e8ede6"; ink="#1d352a";muted="#4a6255";border="#bfcbc0"
    margin,gap,col=36,18,356
    def resized(image,width):
        return image.resize((width,round(image.height*width/image.width)),Image.Resampling.LANCZOS)
    uppers=[resized(im,col) for im in (home,square,grid,listing)]
    lower_width=2*col+gap
    lowers=[resized(im,lower_width) for im in (hidden,shown)]
    upper_y=112
    lower_y=upper_y+max(im.height for im in uppers)+68
    board=Image.new("RGB",(margin*2+4*col+3*gap,lower_y+max(im.height for im in lowers)+margin),paper)
    draw=ImageDraw.Draw(board)
    draw.text((margin,18),"图枝 2.1 · 画册与阅读",font=font(34,True),fill=ink)
    draw.text((margin,upper_y-31),"首页 · 系统与导入分区",font=font(19,True),fill=muted)
    draw.text((margin+col+gap,upper_y-31),"首页 · 正方形文字叠图",font=font(19,True),fill=muted)
    draw.text((margin+(col+gap)*2,upper_y-31),"同一文件夹 · 缩略图",font=font(19,True),fill=muted)
    draw.text((margin+(col+gap)*3,upper_y-31),"同一文件夹 · 列表",font=font(19,True),fill=muted)
    for i,img in enumerate(uppers):
        x=margin+i*(col+gap);board.paste(img,(x,upper_y));draw.rectangle((x,upper_y,x+img.width-1,upper_y+img.height-1),outline=border)
    idx=resized(index,lower_width)
    index_x=margin+2*(col+gap);index_y=upper_y+max(uppers[2].height,uppers[3].height)+48
    if index_y+idx.height+45>lower_y:
        idx=idx.resize((round(idx.width*(lower_y-index_y-45)/idx.height),lower_y-index_y-45),Image.Resampling.LANCZOS)
    draw.text((index_x,index_y-30),"同一批画册 · 位置索引",font=font(19,True),fill=muted)
    board.paste(idx,(index_x,index_y));draw.rectangle((index_x,index_y,index_x+idx.width-1,index_y+idx.height-1),outline=border)
    for i,(img,label) in enumerate(zip(lowers,("同一张图 · 默认沉浸","同一张图 · 浮动工具、胶片带与进度条"))):
        x=margin+i*(lower_width+gap);draw.text((x,lower_y-32),label,font=font(19,True),fill=muted)
        board.paste(img,(x,lower_y))
    output=Path(__file__).with_name("preview.webp")
    board.save(output,format="WEBP",quality=92,method=6)
    print(output,board.size)


if __name__=="__main__":
    parser=argparse.ArgumentParser()
    parser.add_argument("--chrome",default=r"C:\Program Files\Google\Chrome\Application\chrome.exe")
    capture(parser.parse_args().chrome)
