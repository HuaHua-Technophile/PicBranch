"""Exercise the shipped standalone HTML in Chromium, including real responsive geometry."""
import argparse
import io
from importlib.util import module_from_spec, spec_from_file_location
from pathlib import Path

from PIL import Image
from playwright.sync_api import sync_playwright

ROOT = Path(__file__).resolve().parent
spec = spec_from_file_location("local_export", ROOT / "export.py")
exporter = module_from_spec(spec)
spec.loader.exec_module(exporter)


class Review:
    def __init__(self, p):
        self.p = p

    def action(self, name):
        return self.p.locator(f'[data-act="{name}"]:visible').last

    def setting(self, key):
        return self.p.locator(f'dialog[open] [data-opt="{key}"]')

    def press(self, name):
        self.action(name).click()

    def layout(self, key, value):
        self.p.locator(f'[data-key="{key}"][data-val="{value}"]').click()

    def album(self, key):
        self.p.locator(f'[data-act="album"][data-album="{key}"]').click()
        self.p.locator(f'.explorer[data-album="{key}"][data-dir=""]').wait_for()

    def folder(self, path):
        self.p.locator(f'[data-act="folder"][data-dir="{path}"]').click()
        self.p.locator(f'.explorer[data-dir="{path}"]').wait_for()

    def open(self, image):
        self.p.locator(f'[data-act="open"][data-id="{image}"]').click()
        self.p.locator('.viewer .photo-area img').first.wait_for()
        assert not self.p.locator('.viewer-head').count()
        assert self.action('hide').get_attribute('aria-label') == '显示看图工具'
        self.settle()

    def settle(self):
        self.p.wait_for_function("Array.from(document.querySelectorAll('#app img')).every(i=>i.complete&&i.naturalWidth>0)")
        self.p.evaluate("() => new Promise(resolve=>requestAnimationFrame(()=>requestAnimationFrame(resolve)))")

    def children(self):
        return self.p.locator('.explorer [data-act="folder"], .explorer [data-act="open"]').evaluate_all(
            "nodes=>nodes.map(n=>[n.dataset.act,n.dataset.dir||n.dataset.id])")

    def geometry(self):
        return self.p.locator('.frame').evaluate("""frame=>{
            const r=el=>{const b=el.getBoundingClientRect();return [b.x,b.y,b.width,b.height]};
            const image=frame.querySelector('.photo-area img');
            return {canvas:r(frame),image:r(image),natural:[image.naturalWidth,image.naturalHeight]};
        }""")


def same_routes(ui):
    p = ui.p
    baseline = None
    for style in ('albums','locations'):
        ui.layout('home',style)
        assert p.locator('[data-source-group="system"] [data-entry]').evaluate_all("e=>e.map(n=>n.dataset.entry)") == ['apollo','alpha']
        assert p.locator('[data-source-group="imported"] [data-entry]').evaluate_all("e=>e.map(n=>n.dataset.entry)") == ['earth','orbit']
        for bucket in ('apollo','alpha'):
            ui.album(bucket)
            assert all(kind=='open' for kind,_ in ui.children())
            assert p.locator('[data-act="all-pictures"]').count()==0
            ui.press('back')
        ui.album('earth')
        root = ui.children()
        assert ['folder','大陆'] in root and ['open','sts066-88-056'] in root
        assert ['folder','大陆/沙漠'] not in root
        ui.folder('大陆')
        middle = ui.children()
        assert ['folder','大陆/沙漠'] in middle and ['open','STS066-117-014'] in middle
        ui.press('all-pictures')
        assert p.locator('.explorer').get_attribute('data-flat')=='true'
        assert len(ui.children())==4 and all(kind=='open' for kind,_ in ui.children())
        assert p.locator('[data-id="iss043e284951"] .image-folder').inner_text()=='沙漠'
        ui.open('iss043e284951');ui.press('hide')
        assert p.locator('#pageCount').inner_text().endswith('/ 4')
        ui.press('back')
        assert p.locator('.explorer').get_attribute('data-flat')=='true'
        p.locator('.explorer-path [data-dir=""]').click()
        assert p.locator('.explorer').get_attribute('data-flat')=='true' and len(ui.children())==6
        p.locator('.explorer-path [data-dir=""]').click()
        assert p.locator('.explorer').get_attribute('data-flat')=='false'
        ui.folder('大陆');ui.press('all-pictures')
        ui.press('folder-view');assert p.locator('.explorer').get_attribute('data-dir')=='大陆'
        assert ui.children()==middle
        ui.layout('grid','list')
        assert p.locator('.explorer').get_attribute('data-dir') == '大陆' and ui.children() == middle
        ui.folder('大陆/沙漠')
        leaf = ui.children()
        assert leaf == [['open','iss043e284951']]
        ui.layout('grid','grid')
        assert p.locator('.explorer').get_attribute('data-dir') == '大陆/沙漠' and ui.children() == leaf
        if baseline is None: baseline = (root,middle,leaf)
        else: assert baseline == (root,middle,leaf)
        ui.open('iss043e284951')
        ui.press('hide'); assert p.locator('#pageCount').inner_text() == '1 / 1'
        ui.press('back'); assert p.locator('.explorer').get_attribute('data-dir') == '大陆/沙漠'
        p.locator('.explorer-path [data-dir=""]').click()
        assert p.locator('.explorer').get_attribute('data-dir') == ''
        ui.press('all-pictures');assert len(ui.children())==6
        ui.press('back')
        ui.press('back')
    print("PASS two home layouts, breadcrumb jumps, direct reader scope and subtree traversal")


def home_variants(ui):
    p = ui.p
    keys = [('showLast','last'),('showName','name'),('showPath','path'),('showCount','count')]
    for mode in ('albums','locations'):
        ui.layout('home',mode);ui.press('home-display')
        if mode=='locations':assert p.locator('.index-mark').count()==4 and not p.locator('.album-main img').count()
        for mask in range(16):
            expected = set()
            for i,(k,field) in enumerate(keys):
                enabled = bool(mask & (1 << i));ui.setting(k).set_checked(enabled)
                if enabled:expected.add(field)
            actual = set(p.locator('[data-entry="earth"] [data-field]').evaluate_all("n=>n.map(x=>x.dataset.field)"))
            assert actual == expected,(mode,mask,actual,expected)
            assert not p.locator('[data-entry="orbit"] [data-field="last"]').count()
        ui.press('close')
    ui.layout('home','albums')
    for overlay in (False,True):
        for crop in (False,True):
            ui.press('home-display');ui.setting('overlayText').set_checked(overlay);ui.setting('cropCover').set_checked(crop);ui.press('close')
            ui.settle()
            card=p.locator('[data-entry="earth"]')
            width,height,infoInside,fit=card.evaluate("""el=>{
                const c=el.querySelector('.cover-frame'),r=c.getBoundingClientRect();
                return [r.width,r.height,c.contains(el.querySelector('.album-fields')),getComputedStyle(c.querySelector('img')).objectFit];
            }""")
            assert infoInside == overlay and fit == ('cover' if crop else 'contain')
            if overlay: assert abs(width-height)<1,(width,height)
            if not overlay:
                cover=card.locator('.cover-frame')
                shot=Image.open(io.BytesIO(cover.screenshot())).convert('RGB')
                natural=cover.locator('img').evaluate('i=>[i.naturalWidth,i.naturalHeight]')
                scale=min(shot.width/natural[0],shot.height/natural[1])
                pad_x=(shot.width-natural[0]*scale)/2;pad_y=(shot.height-natural[1]*scale)/2
                if pad_x>pad_y: sample=(int(pad_x/2),int(shot.height*.4))
                else: sample=(int(shot.width*.4),int(pad_y/2))
                pixel=shot.getpixel(sample)
                shade=(238,241,233)
                assert (max(abs(a-b) for a,b in zip(pixel,shade))<3) == (not crop),(pixel,fit)
                print(f"cover crop={crop} {width:.1f}x{height:.1f}, raster edge {pixel}")
    # The only automatic resume is an explicitly selected menu command.
    p.reload();ui.album('earth');ui.press('back')
    p.locator('[data-act="album-menu"][data-album="earth"]').click();ui.press('resume')
    ui.press('hide');assert p.locator('#pageCount').inner_text()=='1 / 1'
    ui.press('back');assert p.locator('.explorer').count()==0 and p.locator('[data-entry="earth"]').count()==1
    print("PASS 32 field combinations, four cover combinations, explicit resume")


def same_box(first,second):
    maximum=0
    for key in ('canvas','image'):
        delta=max(abs(a-b) for a,b in zip(first[key],second[key]))
        assert delta<.05,(key,first,second)
        maximum=max(maximum,delta)
    return maximum


def overlay_and_fit(ui,width,height,group='alpha',file='alpha'):
    p=ui.p;p.set_viewport_size({'width':width,'height':height});p.reload()
    ui.album(group);ui.open(file)
    start=ui.geometry()
    cw,ch=start['canvas'][2:];w,h=start['image'][2:];nw,nh=start['natural']
    scale=min(cw/nw,ch/nh)
    assert abs(w-nw*scale)<.06 and abs(h-nh*scale)<.06,(start,scale)
    assert start['canvas'][:2]==[0,0] and abs(cw-width)<.1 and abs(ch-height)<.1
    if group=='alpha':assert scale>1
    else:assert scale<1
    p.evaluate("window.qaImage=document.querySelector('.photo-area img')")
    ui.press('hide');drift=same_box(start,ui.geometry())
    for film,seek in [(False,False),(True,False),(False,True),(True,True)]:
        ui.press('read-tools')
        assert ui.setting('fit').input_value()=='contain'
        options=ui.setting('fit').locator('option').all_text_contents()
        assert '适应图' in options and '原始尺寸' not in options
        ui.setting('film').set_checked(film);ui.setting('seek').set_checked(seek);ui.press('close')
        assert p.locator('.film').is_visible()==film and p.locator('#seek').is_visible()==seek
        drift=max(drift,same_box(start,ui.geometry()))
        ui.press('hide');assert not p.locator('.film,#seek,.viewer-head,.viewer-foot').count();drift=max(drift,same_box(start,ui.geometry()))
        ui.press('hide');drift=max(drift,same_box(start,ui.geometry()))
        assert p.evaluate("window.qaImage===document.querySelector('.photo-area img')")
    print(f"PASS {width}x{height} canvas, {nw}x{nh} image => {w:.2f}x{h:.2f}, scale={scale:.4f}, max overlay delta={drift:.4f} CSS px")
    ui.press('back');ui.press('back')


def preserved_reader(ui):
    p=ui.p;p.set_viewport_size({'width':900,'height':720})
    ui.album('earth');ui.press('all-pictures');ui.open('sts066-88-056');ui.press('hide')
    ui.press('read-tools');ui.setting('seek').check();ui.setting('film').check()
    p.locator('dialog summary').filter(has_text='沉浸数据').click()
    ui.setting('info').check();ui.action('template').click();ui.press('close')
    p.locator('#seek').fill('3');p.locator('#seek').dispatch_event('change')
    assert p.locator('#pageCount').inner_text()=='4 / 6'
    ui.press('hide');assert '4/6' in p.locator('.data-overlay').inner_text()
    ui.press('hide');ui.press('paint');ui.setting('negative').check();ui.action('bg').click();ui.press('close')
    assert 'invert(1)' in p.locator('.photo-area img').evaluate('e=>getComputedStyle(e).filter')
    assert p.locator('.backdrop img').is_visible()
    for axis,scroll in [('vertical','scrollTop'),('horizontal','scrollLeft')]:
        ui.press('read-tools');ui.setting('mode').select_option(axis);ui.press('close')
        frames=p.locator('.frames.'+axis)
        distance=frames.evaluate("(e,key)=>{e[key]=137;return e[key]}",scroll)
        assert distance>50
        ui.press('hide');ui.press('hide')
        assert abs(frames.evaluate('(e,key)=>e[key]',scroll)-distance)<1
    ui.press('read-tools');ui.setting('mode').select_option('page');ui.setting('edge').select_option('wrap');ui.press('close')
    p.locator('#seek').fill('5');p.locator('#seek').dispatch_event('change');ui.press('next')
    assert p.locator('#pageCount').inner_text()=='1 / 6'
    ui.press('read-tools');ui.setting('random').check();assert ui.setting('randomBack').input_value()=='draw';ui.press('close')
    ordinal=lambda:p.locator('#pageCount').inner_text()
    seen={ordinal()}
    for direction in ['prev','next','prev','next','prev']:
        ui.press(direction);assert ordinal() not in seen;seen.add(ordinal())
    assert len(seen)==6
    ui.press('read-tools');ui.setting('random').uncheck();ui.setting('randomBack').select_option('history');ui.setting('random').check();ui.press('close')
    old=ordinal();ui.press('prev');extended=ordinal();assert extended!=old
    ui.press('next');assert ordinal()==old;ui.press('prev');assert ordinal()==extended
    ui.press('drop');ui.press('close');assert '/ 6' in ordinal()
    ui.press('drop');ui.press('delete');assert '/ 5' in ordinal()
    p.reload();p.emulate_media(color_scheme='dark')
    assert p.locator('body').evaluate('e=>getComputedStyle(e).backgroundColor')=='rgb(0, 0, 0)'
    for width in (360,768,1100):
        p.set_viewport_size({'width':width,'height':800})
        assert p.evaluate('document.documentElement.scrollWidth<=innerWidth+1')
    print("PASS captions, filters, continuous offset, shuffle/history, simulated delete/cancel, night theme and responsive widths")


def verify(chrome):
    target=exporter.export()
    with sync_playwright() as pw:
        browser=pw.chromium.launch(executable_path=chrome,headless=True,args=['--disable-background-networking'])
        try:
            p=browser.new_page(viewport={'width':1140,'height':820},color_scheme='light')
            errors,external=[],[]
            p.on('pageerror',lambda e:errors.append(str(e)))
            p.on('request',lambda r:external.append(r.url) if r.url.startswith(('http:','https:')) else None)
            p.goto(target.as_uri());ui=Review(p)
            p.evaluate("localStorage.setItem('picbranch-one-reader-v2',JSON.stringify({opt:{fit:'original'}}))")
            p.reload();ui.settle()
            assert p.evaluate("JSON.parse(localStorage.getItem('picbranch-one-reader-v2.1')).opt.fit")=='contain'
            same_routes(ui);home_variants(ui)
            overlay_and_fit(ui,360,800);overlay_and_fit(ui,1024,768)
            overlay_and_fit(ui,360,800,'earth','sts066-88-056')
            preserved_reader(ui)
            assert not errors and not external,(errors,external)
            print('PASS migration from original to contain, offline only')
        finally:browser.close()


if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('--chrome', default=r'C:\Program Files\Google\Chrome\Application\chrome.exe')
    verify(parser.parse_args().chrome)
