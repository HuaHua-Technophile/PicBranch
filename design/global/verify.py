"""Exercise the standalone prototype in Chrome. --overview creates overview.png using actual browser screenshots."""
import argparse
import os
import shutil
import sys
import tempfile
from pathlib import Path

sys.dont_write_bytecode = True
from export import export

PLANS = [("roam", "漫游", "底部导航"), ("archive", "档案馆", "主抽屉"), ("studio", "校片台", "双工作区"),
         ("shelf", "画册架", "来源中心"), ("tasks", "看片进度", "任务面板")]


def chrome_exe(value):
    for path in (value, os.getenv("CHROME_PATH"), shutil.which("google-chrome"), shutil.which("chromium"),
                 r"C:\Program Files\Google\Chrome\Application\chrome.exe",
                 "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"):
        if path and Path(path).is_file():
            return path
    raise RuntimeError("Specify --chrome with the path to a Chrome or Chromium executable")


def action(page, name, extra=""):
    selector = f'[data-action="{name}"]{extra}:visible:not(.scrim)'
    overlay = page.locator("#app .overlay " + selector)
    return overlay.first if overlay.count() else page.locator("#app " + selector).first


def stable(page):
    page.wait_for_function("Array.from(document.querySelectorAll('#app img')).every(i => i.complete && i.naturalWidth > 0)")
    page.evaluate("() => new Promise(resolve=>requestAnimationFrame(()=>requestAnimationFrame(resolve)))")


def screen(page, expected):
    page.locator(f'#app[data-screen="{expected}"]').wait_for()


def select_pref(page, name, value):
    page.locator(f'#app select[data-pref="{name}"]').select_option(value)


def go_settings(page, plan, section):
    page.locator('[data-action="restart"]').click()
    if plan=="archive":
        action(page,"menu").click()
    if plan=="shelf":
        action(page,"prefs-hub").click()
    else:
        action(page,"settings").click()
    if plan=="shelf" or plan=="archive":
        action(page,"settings-section",f'[data-section="{section}"]').click()
    screen(page,"settings")


def open_grid(page, plan):
    if plan == "archive":
        action(page, "menu").click()
        action(page, "all").last.click()
    elif plan == "shelf":
        action(page, "collection", '[data-source="moon"]').click()
        screen(page,"album")
        action(page, "browse").click()
    elif plan == "tasks":
        action(page, "task", '[data-task="dupes"]').click()
    else:
        action(page, "all").click()
    screen(page,"grid")


def assert_flow(browser, uri, plan, errors):
    with browser.new_context(viewport={"width":1280,"height":890}, color_scheme="light", reduced_motion="reduce") as ctx:
        page = ctx.new_page()
        page.set_default_timeout(4000)
        page.on("pageerror", lambda error: errors.append(str(error)))
        page.goto(f"{uri}?scheme={plan}")
        stable(page)
        home = page.locator("#app").inner_text()
        for group,fields in [("browse",{"homeStyle":"index","layout":"list","theme":"dark"}),
                             ("view",{"viewer":"proof","single":"next","double":"zoom","fit":"stretch"}),
                             ("color",{"memory":"photo"})]:
            go_settings(page,plan,group)
            for pref,value in fields.items():select_pref(page,pref,value)
        action(page,"toggle-color",'[data-color="gray"]').click()
        assert page.locator("#app").get_attribute("data-theme") == "dark"
        page.locator('[data-action="restart"]').click()
        screen(page,"home")
        if plan == "archive":
            assert page.locator(".dir-row").count() > 1
        else:
            assert page.locator("#app").inner_text() != home
        if plan == "studio":
            action(page,"pick").nth(0).click()
            page.locator('[data-device="tablet"]').click()
            assert page.locator(".pick-pane").is_visible() and page.locator(".inspect-pane").is_visible()
        if plan == "shelf":
            go_settings(page,plan,"browse")
            select_pref(page,"homeStyle","cover")
            page.locator('[data-action="restart"]').click()
        open_grid(page,plan)
        assert page.locator(".photo-group.list").count() == 1
        if plan == "tasks":
            assert page.locator(".photo-card").count() == 2
        action(page,"layout",'[data-value="grid"]').click()
        assert page.locator(".photo-group.grid").count() == 1
        cards = page.locator(".photo-card")
        ids = [el.get_attribute("data-id") for el in cards.all()]
        cards.first.click()
        screen(page,"viewer")
        stable(page)
        assert page.locator(".film").is_visible()
        assert page.locator(".view-image").evaluate("e=>getComputedStyle(e).filter") == "grayscale(1)"
        size = page.locator(".surface").evaluate("e=>[e.clientWidth,e.clientHeight,parseFloat(e.firstChild.style.width),parseFloat(e.firstChild.style.height)]")
        assert size[:2] == size[2:], size
        action(page,"rotate").click()
        stable(page)
        assert "90deg" in page.locator(".view-image").get_attribute("style")
        page.locator(".surface").click()
        page.wait_for_function("id=>document.querySelector('.view-image').dataset.photo===id",arg=ids[1])
        action(page,"prev").click()
        stable(page)
        assert "90deg" in page.locator(".view-image").get_attribute("style")
        before = page.locator(".view-image").evaluate("e=>parseFloat(e.style.width)")
        page.locator(".surface").dblclick(delay=55)
        page.wait_for_function("w=>parseFloat(document.querySelector('.view-image').style.width)>w*1.9",arg=before)
        action(page,"display").click()
        action(page,"toggle-color",'[data-color="negative"]').click()
        stable(page)
        style=page.locator(".view-image").get_attribute("style")
        assert "invert(1)" in style and "grayscale(1)" in style
        action(page,"reset-color").click()
        hue=page.locator('[data-color-range="hue"]')
        hue.evaluate("e=>{e.value=40;e.dispatchEvent(new Event('input',{bubbles:true}));e.dispatchEvent(new Event('change',{bubbles:true}))}")
        assert "40deg" in page.locator(".view-image").get_attribute("style")
        select_pref(page,"viewer","progress")
        action(page,"close").click()
        slider=page.locator("[data-position]")
        assert slider.is_visible()
        slider.evaluate("e=>{e.value=e.max;e.dispatchEvent(new Event('change',{bubbles:true}))}")
        stable(page)
        assert page.locator(".view-image").get_attribute("data-photo")==ids[-1]
        action(page,"display").click()
        select_pref(page,"viewer","immersive")
        action(page,"close").click()
        action(page,"chrome").click()
        assert not page.locator(".viewer footer").is_visible()
        action(page,"back").click()
        screen(page,"grid")
        page.locator('[data-action="restart"]').click()
        page.reload()
        go_settings(page,plan,"view")
        assert page.locator('[data-pref="single"]').input_value()=="next"
        go_settings(page,plan,"color")
        assert page.locator('[data-color-range="hue"]').input_value()=="40"
        if plan == "tasks":
            page.locator('[data-action="restart"]').click()
            action(page,"task",'[data-task="review"]').click()
            if not action(page,"confirm").is_visible():
                action(page,"chrome").click()
            action(page,"confirm").click()
            page.locator('[data-action="restart"]').click()
            assert "1 / 12 张已确认" in page.locator(".queue-list").inner_text()


def touch_and_geometry(browser, uri):
    with browser.new_context(viewport={"width":412,"height":915},has_touch=True,is_mobile=True,color_scheme="dark") as ctx:
        page=ctx.new_page()
        remote=[]
        page.on("request",lambda request: remote.append(request.url) if request.url.startswith(("http:","https:")) else None)
        page.goto(uri+"?scheme=roam&screen=viewer&mode=progress")
        stable(page)
        first=page.locator(".view-image").get_attribute("data-photo")
        box=page.locator(".surface").bounding_box()
        x,y=box["x"],box["y"]+box["height"]*.5
        page.touchscreen.tap(x+.83*box["width"],y)
        page.wait_for_function("id=>document.querySelector('.view-image').dataset.photo!==id",arg=first)
        stable(page)
        before=page.locator(".view-image").evaluate("e=>parseFloat(e.style.width)")
        for _ in range(2):
            page.touchscreen.tap(x+.5*box["width"],y)
            page.wait_for_timeout(55)
        page.wait_for_function("w=>parseFloat(document.querySelector('.view-image').style.width)>w*1.9",arg=before)
        second=page.locator(".view-image").get_attribute("data-photo")
        cdp=ctx.new_cdp_session(page)
        for i in range(8):
            cdp.send("Input.dispatchTouchEvent",{"type":"touchStart" if i==0 else "touchMove",
                     "touchPoints":[{"x":x+box["width"]*(.76-i*.07),"y":y}]})
        cdp.send("Input.dispatchTouchEvent",{"type":"touchEnd","touchPoints":[]})
        page.wait_for_function("id=>document.querySelector('.view-image').dataset.photo!==id",arg=second)
        action(page,"display").click()
        select_pref(page,"fit","actual")
        action(page,"close").click()
        stable(page)
        assert page.locator(".view-image").evaluate("e=>parseFloat(e.style.width)===e.naturalWidth")
        action(page,"back").click()
        assert page.locator("#app").evaluate("e=>getComputedStyle(e).backgroundColor")=="rgb(0, 0, 0)"
        assert not remote, remote
        print("PASS mobile touch, original size, system dark, offline")


def overview(browser, uri, out):
    from PIL import Image, ImageDraw, ImageFont

    def font(size, bold=False):
        for name in (r"C:\Windows\Fonts\msyhbd.ttc" if bold else r"C:\Windows\Fonts\msyh.ttc",
                     "/System/Library/Fonts/PingFang.ttc",
                     "/usr/share/fonts/opentype/noto/NotoSansCJK-Bold.ttc" if bold else "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc"):
            if Path(name).exists(): return ImageFont.truetype(name,size)
        raise RuntimeError("A Chinese UI font is required to render overview captions")

    board=Image.new("RGB",(1770,1410),"#e8eae4")
    draw=ImageDraw.Draw(board)
    draw.text((34,18),"图枝  /  五套全局布局",font=font(35,True),fill="#263a33")
    draw.text((35,71),"五种首页和导航路径 · Chrome 离线原型实拍",font=font(17),fill="#53655e")
    with tempfile.TemporaryDirectory(prefix="PicBranch-global-captures-") as temp:
        def shot(plan,w,h,suffix="",click=None):
            with browser.new_context(viewport={"width":w,"height":h},device_scale_factor=1,color_scheme="light") as ctx:
                p=ctx.new_page()
                p.goto(f"{uri}?capture=1&scheme={plan}{suffix}")
                stable(p)
                if click: click(p); stable(p)
                if plan=="studio" and w>=760:
                    assert p.locator(".pick-pane").is_visible() and p.locator(".inspect-pane").is_visible()
                target=Path(temp)/(plan+str(w)+".png")
                p.locator("#app").screenshot(path=str(target))
                with Image.open(target) as im: return im.convert("RGB").copy()
        for i,(plan,title,kind) in enumerate(PLANS):
            x=35+i*344
            draw.text((x,114),title,font=font(22,True),fill="#1f3029")
            draw.text((x+94,120),kind,font=font(14),fill="#58695e")
            board.paste(shot(plan,323,490),(x,155))
        for i,(plan,title,kind) in enumerate(PLANS):
            x=35+i*344
            name={"roam":"底栏 → 设置","archive":"主抽屉 → 设置索引","studio":"工作区 → 校片偏好","shelf":"来源 → 来源与显示","tasks":"任务队列 → 流程设置"}[plan]
            draw.text((x,679),name,font=font(18,True),fill="#263a33")
            def show_settings(p, plan=plan):
                if plan=="archive":action(p,"menu").click()
                action(p,"prefs-hub" if plan=="shelf" else "settings").click()
            board.paste(shot(plan,323,260,click=show_settings),(x,720))
        lower=[
            ("archive","抽屉内切换来源",lambda p:action(p,"menu").click(),""),
            ("studio","宽窗同时选片和检查",None,"&device=tablet"),
            ("tasks","查看器按进度跳转",None,"&screen=viewer&mode=progress&id=as11-40-5903"),
        ]
        for i,(plan,title,click,params) in enumerate(lower):
            x=35+i*575
            draw.text((x,1020),title,font=font(19,True),fill="#263a33")
            snap=shot(plan,780,435,params,click) if plan=="studio" else shot(plan,550,307,params,click)
            board.paste(snap.resize((550,307),Image.Resampling.LANCZOS),(x,1062))
        board.save(out,optimize=True)


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--chrome")
    parser.add_argument("--overview",action="store_true")
    args=parser.parse_args()
    source=Path(__file__).resolve().parent
    uri=export().as_uri()
    from playwright.sync_api import sync_playwright
    errors=[]
    with sync_playwright() as pl:
        browser=pl.chromium.launch(executable_path=chrome_exe(args.chrome),headless=True,
                                   args=["--disable-background-networking","--disable-component-update","--no-first-run"])
        try:
            for plan,_,_ in PLANS:
                assert_flow(browser,uri,plan,errors)
                print("PASS",plan)
            if errors:
                raise AssertionError(errors)
            touch_and_geometry(browser,uri)
            if args.overview:
                overview(browser,uri,source/"overview.png")
                print(source/"overview.png")
        finally:
            browser.close()


if __name__ == "__main__":
    main()
