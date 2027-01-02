// With Playwright available, run node site/check-browser.cjs <build.py output>.
// Intercept requests under a project subpath. No network or user profile.
const assert = require('node:assert/strict');
const path = require('node:path');
const { chromium } = require('playwright');

const root = path.resolve(process.argv[2] || '');
const base = 'https://site.invalid/PicBranch/';
const languages = ['zh-Hans', 'en', 'es', 'pt', 'fr', 'ja', 'ru'];

async function localPage(browser, mobile, options = {}) {
  const page = await browser.newPage({
    isMobile: mobile, hasTouch: mobile, reducedMotion: 'reduce',
    viewport: mobile ? {width: 375, height: 740} : {width: 1440, height: 960},
    ...options
  });
  await page.route('**/*', route => {
    const url = route.request().url();
    if (!url.startsWith(base)) return route.abort();
    const file = url.slice(base.length).split(/[?#]/)[0];
    return route.fulfill({path: path.join(root, file.endsWith('/') || !file ? file + 'index.html' : file)});
  });
  return page;
}

async function checkStatic(browser, mobile) {
  const page = await localPage(browser, mobile, {javaScriptEnabled: false, colorScheme: 'dark'});
  await page.goto(base + 'fr/');
  assert.equal(await page.locator('[data-message]:visible').count(), 0);
  const download = page.locator('.header-content > nav a[href="#download"]');
  if (mobile) await download.tap();
  else await download.press('Enter');
  await page.waitForURL('**/#download');
  const visible = await page.locator('#download-title').evaluate(el => {
    const box = el.getBoundingClientRect();
    return document.elementFromPoint(box.x + box.width / 2, box.y + box.height / 2) === el;
  });
  assert(visible, 'static navigation hides download heading');
  assert.equal(await page.locator('#download .actions a:visible').count(), 2);
  assert.equal(await page.locator('body').evaluate(el => getComputedStyle(el).backgroundColor), 'rgb(16, 31, 36)');
  await page.locator('#languages summary').click();
  await page.locator('#languages a[lang="en"]').click();
  await page.waitForURL('**/en/');
  await page.locator('#screenshots .phone').first().click();
  await page.waitForURL('**/en/folders.webp*');
  await page.close();
  console.log('No JS, dark', mobile ? 'touch' : 'keyboard', 'OK');
}

async function check(browser, mobile) {
  const page = await localPage(browser, mobile);
  const errors = [];
  page.on('pageerror', error => errors.push(error.message));
  page.on('request', request => {
    if (new URL(request.url()).pathname.endsWith('/liquidGL.js')) errors.push('unexpected effects in reduced motion');
  });
  const activate = locator => mobile ? locator.tap() : locator.press('Enter');
  const navigate = async id => {
    if (mobile) await activate(page.locator('#compact-nav summary'));
    const nav = mobile ? '#compact-nav' : '.header-content > nav';
    await activate(page.locator(nav + ' a[href="#' + id + '"]'));
    await page.waitForURL('**/#' + id);
  };
  const menu = page.locator('#languages summary');
  for (const [i, lang] of languages.entries()) {
    await page.goto(base + (i ? lang + '/' : ''));
    await page.waitForSelector('.hh-choice:visible');
    for (const width of mobile ? [320, 361, 601, 375] : [801, 1161, 1440]) {
      await page.setViewportSize({width, height: mobile ? 740 : 960});
      const overflow = await page.evaluate(() => {
        const nodes = document.querySelectorAll('header, main, .panel .el-scrollbar__wrap, .actions, footer');
        return [...nodes].some(node => node.scrollWidth > node.clientWidth + 1);
      });
      assert(!overflow, lang + ' overflow at ' + width);
      const layout = await page.evaluate(() => {
        const directory = document.querySelector('.directory').getBoundingClientRect();
        const firstStep = document.querySelector('.workflow-steps article').getBoundingClientRect();
        const previews = Array.from(document.querySelectorAll('.screen-previews a'));
        return {
          directoryPlaced: innerWidth <= 800 ? directory.bottom <= firstStep.top :
            Math.abs(directory.top - firstStep.top) < 2 && directory.right <= firstStep.right + 1,
          smallLinks: Array.from(document.querySelectorAll('.shot-links a')).filter(link => link.getBoundingClientRect().height < 44).length,
          previews: previews.filter(link => link.querySelector('img').src === link.href).length,
          previewsFit: previews.every(link => link.getBoundingClientRect().width <= link.parentElement.clientWidth),
          captionsFit: [...document.querySelectorAll('.screen-previews figcaption')].every(caption => caption.scrollWidth <= caption.clientWidth + 1),
          previewsSideBySide: previews[0].parentElement.offsetTop === previews[1].parentElement.offsetTop && previews[0].parentElement.offsetLeft < previews[1].parentElement.offsetLeft,
        };
      });
      assert.deepEqual(layout, {directoryPlaced: true, smallLinks: 0, previews: 2, previewsFit: true, captionsFit: true, previewsSideBySide: true}, lang + ' visual layout at ' + width);
      // The longest heading used to leave its final letter on a separate line.
      if (lang === 'ru') {
        const lines = await page.locator('#interface figcaption strong').first().evaluate(el => {
          const word = el.textContent.split(' ')[0];
          const range = new Range();
          range.setStart(el.firstChild, 0);
          range.setEnd(el.firstChild, word.length);
          return range.getClientRects().length;
        });
        assert.equal(lines, 1, 'split Russian caption at ' + width);
      }
    }
    // Explicit text enlargement stresses narrow and expanded navigation layouts.
    await page.setViewportSize({width: mobile ? 320 : 1161, height: mobile ? 740 : 500});
    const enlarged = await page.addStyleTag({content: ':root {font-size:32px !important}'});
    assert(await page.evaluate(() => [...document.querySelectorAll('header, .header-content, main, .actions, .surface, .shot-links, footer')].every(node => node.scrollWidth <= node.clientWidth + 1)), lang + ' 200% text overflow');
    assert(await page.locator('#compact-nav summary').isVisible(), lang + ' compact navigation at 200%');
    await activate(page.locator('#compact-nav summary'));
    assert(await page.locator('#compact-nav a[href="#reader"]').isVisible(), lang + ' compact reader link at 200%');
    await page.keyboard.press('Escape');
    await enlarged.evaluate(style => style.remove());
    await page.setViewportSize({width: mobile ? 375 : 1440, height: mobile ? 740 : 960});
    await activate(menu);
    await page.keyboard.press('Tab');
    assert(await page.locator('#languages a').first().evaluate(el => el === document.activeElement));
    await page.keyboard.press('Escape');
    assert(await menu.evaluate(el => el === document.activeElement));

    await navigate('screenshots');
    const image = page.locator('#screenshots .phone').first();
    await page.keyboard.press('Tab');
    assert(await image.evaluate(el => el === document.activeElement));
    await image.scrollIntoViewIfNeeded();
    const before = await image.boundingBox();
    await activate(image);
    await page.waitForURL('**/folders.webp*');
    await page.goBack();
    await page.waitForSelector('#screenshots .phone:focus');
    assert(Math.abs((await image.boundingBox()).y - before.y) < 2, lang + ' image return');

    await navigate('reader');
    const editor = page.locator('.screen-previews .phone').last();
    await editor.scrollIntoViewIfNeeded();
    await page.waitForFunction(() => [...document.querySelectorAll('.screen-previews img')].every(img => img.complete && img.naturalWidth === 1440 && img.naturalHeight === 3200));
    const editorUrl = await editor.evaluate(link => link.href);
    await activate(editor);
    await page.waitForURL(editorUrl);
    await page.goBack();
    await page.waitForSelector('.screen-previews .phone:focus');

    await navigate('download');
    await activate(menu);
    const next = languages[(i + 1) % languages.length];
    await activate(page.locator('#languages a[lang="' + next + '"]'));
    await page.waitForSelector('html[lang="' + next + '"] .hh-choice:visible');
    assert.equal(new URL(page.url()).hash, '#download');
    await page.goBack();
    await page.waitForSelector('#languages summary:focus');
    assert((await page.locator('#download').boundingBox()).y < page.viewportSize().height);
    console.log(lang, mobile ? 'touch' : 'keyboard', 'OK');
  }
  assert.deepEqual(errors, []);
  await page.close();
}

async function checkFeedback(browser) {
  for (const [i, lang] of languages.entries()) {
    const mobile = i % 2 === 0;
    const page = await localPage(browser, mobile);
    const copy = require('./locales/' + lang.split('-')[0] + '.json');
    const draft = '  Test 😀\n第二行  ';
    const requests = [];
    let reply;
    // The catch-all route in localPage blocks every other remote URL.
    await page.route('https://pc.hua31.com/api/feedback', route => {
      requests.push(route.request().postDataJSON());
      return reply(route);
    });
    await page.clock.install();
    await page.goto(base + (i ? lang + '/' : ''));
    const activate = selector => mobile ? page.tap(selector) : page.press(selector, 'Enter');
    const field = page.locator('#message-body');
    const submit = '#message [type=submit]';
    const wait = key => page.waitForFunction(text =>
      document.querySelector('#message [role=status]').textContent === text &&
      !document.querySelector('#message-body').readOnly, copy[key]);
    await activate('.hero [data-message]');
    await field.fill(draft);
    let held;
    reply = route => { held = route; };
    await activate(submit);
    await page.evaluate(() => document.querySelector('#message form').requestSubmit());
    await page.waitForFunction(() => document.querySelector('#message-body').readOnly);
    await activate('#message [data-close]');
    await page.clock.fastForward(15001);
    await wait('fb_unknown');
    assert.equal(requests.length, 1);
    await held.abort().catch(() => {});
    await activate('#download [data-message]');
    assert.equal(await field.inputValue(), draft);
    for (const [status, body, key] of [
      [0, '', 'fb_unknown'], [201, 'invalid', 'fb_unknown'], [200, '{}', 'fb_unknown'],
      [204, '', 'fb_unknown'], [503, 'unavailable', 'fb_unknown'], [403, '', 'fb_error'],
      [200, '{"ok":false}', 'fb_error'], [429, '', 'fb_limit'], [409, '', 'fb_duplicate']
    ]) {
      reply = route => status ? route.fulfill({status, body, headers: {'access-control-allow-origin':'*'}}) :
        route.abort('internetdisconnected');
      await activate(submit);
      await wait(key);
      assert.equal(await field.inputValue(), draft);
      if (!status) {
        await page.evaluate(() => document.querySelector('#message form').requestSubmit());
        assert.equal(requests.length, 2);
      }
      await page.clock.fastForward(500);
      assert.equal(await page.isDisabled(submit), status === 409);
    }
    assert.equal(requests.length, 10);
    assert(requests.every(r => r.content === draft.trim() && r.project === 'picbranch'));
    await field.fill(draft + '!');
    reply = route => route.fulfill({status: 201, json: {ok:true}, headers: {'access-control-allow-origin':'*'}});
    await activate(submit);
    await wait('fb_sent');
    assert.equal(await field.inputValue(), '');
    assert.equal(requests.length, 11);
    console.log(lang, 'feedback OK');
    await page.close();
  }
}

async function checkGallery(page) {
  const trigger = page.locator('.art-trigger');
  const gallery = page.locator('.art-gallery button');
  const order = () => gallery.evaluateAll(items => items.map(el => Number(el.dataset.artId)));
  const selected = () => page.locator('html').getAttribute('data-artwork');
  await trigger.click();
  await gallery.first().waitFor();
  assert.equal(await page.locator('.panel.with-scroll .el-scrollbar__wrap').count(), 1);
  const first = await order();
  assert(await page.locator('.art-popup').evaluate(el =>
    el.getBoundingClientRect().height <= Math.min(480, innerHeight * 0.68) + 1 &&
    [...el.querySelectorAll('*')].every(node => getComputedStyle(node).position !== 'sticky')));
  assert(await gallery.locator('canvas').evaluateAll(items =>
    items.length === 57 && items.every(el => el.width === 320 && el.height === 200)));
  assert.deepEqual([...first].sort((a, b) => a - b), Array.from({length: 57}, (_, i) => i));
  await page.keyboard.press('Escape');
  await page.locator('.art-popup').waitFor({state: 'hidden'});
  await trigger.click();
  await gallery.first().waitFor();
  assert.deepEqual(await order(), first);
  assert.equal(String(first[0]), await selected());
  assert.equal(await page.locator('.art-follow input').isChecked(), false);
  await page.locator('.art-remember').click();
  await gallery.last().scrollIntoViewIfNeeded();
  assert(await page.locator('.art-content').evaluate(el => el.scrollTop > 0));
  await page.waitForFunction(() => document.querySelector('.art-gallery button:last-child canvas')?.dataset.variant);
  const id = await gallery.last().getAttribute('data-art-id');
  await gallery.last().click();
  await page.locator('html[data-artwork="' + id + '"]').waitFor({state: 'attached'});
  assert.equal(await selected(), id);
  assert.deepEqual(await order(), first);
  const colors = page.locator('.art-swatches button');
  const colorIds = await colors.evaluateAll(items => items.map(el => Number(el.dataset.colorId)));
  assert.deepEqual(colorIds.sort((a, b) => a - b), Array.from({length: 12}, (_, i) => i));
  await page.locator('.art-swatches button[data-color-id="11"]').click();
  assert.equal(await page.evaluate(() => localStorage.getItem('art-accent')), '11');
  assert.deepEqual(await order(), first);
  await page.keyboard.press('Escape');
  await page.locator('.art-popup').waitFor({state: 'hidden'});
  await trigger.click();
  await gallery.first().waitFor();
  assert.deepEqual(await order(), first);
  await page.reload();
  await page.locator('html[data-artwork="' + id + '"]').waitFor({state: 'attached'});
  assert.equal(await selected(), id);
  await trigger.click();
  assert.equal(await page.locator('.art-gallery [aria-pressed=true]').getAttribute('data-art-id'), id);
  assert.equal(await page.locator('.art-swatches [aria-pressed=true]').getAttribute('data-color-id'), '11');
  const refreshed = await order();
  assert.equal(String(refreshed[0]), id);
  assert.notDeepEqual(refreshed.slice(1), first.slice(0, -1));
  // The last remaining scene used ID 72 before the gallery was compacted.
  await page.locator('.art-gallery button[data-art-id="56"]').click();
  await page.locator('html[data-artwork="56"]').waitFor({state: 'attached'});
  assert.equal(await page.evaluate(() => localStorage.getItem('journal-art')), '72');
  await page.locator('.art-reset').click();
  assert.deepEqual(await order(), refreshed);
  assert.equal(await selected(), '0');
  await page.reload();
  await trigger.waitFor();
  assert.notEqual(await selected(), '0');
}

async function checkMotion(browser, mobile) {
  const page = await localPage(browser, mobile, {reducedMotion: 'no-preference'});
  const errors = [];
  page.on('pageerror', error => errors.push(error.message));
  await page.goto(base + (mobile ? 'ja/' : 'en/'));
  await page.waitForFunction(() => document.documentElement.dataset.optics);
  const menu = page.locator('#languages summary');
  await menu.click();
  await page.keyboard.press('Escape');
  assert.equal(await menu.evaluate(el => el.parentElement.open), false);
  await page.locator('.faq summary').first().click();
  assert.equal(await page.locator('.faq details').first().evaluate(el => el.open), true);
  await page.locator('.faq summary').first().click();
  assert.equal(await page.locator('.faq details').first().evaluate(el => el.open), false);
  await page.locator('.hero [data-message]').click();
  await page.locator('#message [data-close]').click();
  await page.locator('.hero [data-message]').click();
  assert.equal(await page.locator('#message').evaluate(el => el.open), true);
  await page.keyboard.press('Escape');

  // Switch the OS preference during a palette animation, before the resize debounce.
  await page.evaluate(() => {
    const motion = matchMedia('(prefers-reduced-motion: reduce)');
    motion.addEventListener('change', () => {
      window.motionState = [document.documentElement.dataset.optics,
        document.querySelector('.art-popup').getAnimations({subtree: true}).length];
    });
    document.querySelector('.art-trigger').click();
  });
  await page.waitForSelector('.art-popup[open]');
  await page.emulateMedia({reducedMotion: 'reduce'});
  await page.waitForFunction(() => window.motionState);
  assert.deepEqual(await page.evaluate(() => window.motionState), ['frost', 0]);
  await page.keyboard.press('Escape');
  await page.waitForSelector('.art-popup[open]', {state: 'hidden'});

  await checkGallery(page);
  // Forced colors must also disable JS-driven palette animations and decorative rendering.
  await page.emulateMedia({reducedMotion: 'no-preference', forcedColors: 'active'});
  await page.waitForFunction(() => document.querySelector('.hh-sky canvas')?.width === 300);
  const surface = page.locator('.hh-sky canvas');
  assert.deepEqual(await surface.evaluate(el => [el.width, el.height]), [300, 150]);
  await page.evaluate(() => {
    const animate = Element.prototype.animate;
    window.animated = 0;
    Element.prototype.animate = function (...args) {
      window.animated++;
      return animate.apply(this, args);
    };
    document.querySelector('.art-trigger').click();
  });
  await page.waitForSelector('.art-popup[open]');
  await page.locator('.art-swatches button[data-color-id="10"]').click();
  await page.keyboard.press('Escape');
  await page.waitForSelector('.art-popup[open]', {state: 'hidden'});
  assert.equal(await page.evaluate(() => window.animated), 0);
  assert.deepEqual(errors, []);
  await page.close();
  console.log('Motion, preference changes and forced colors', mobile ? 'touch' : 'desktop', 'OK');
}

async function main() {
  assert(process.argv[2], 'Pass the generated site directory');
  const browser = await chromium.launch({channel: process.env.BROWSER_CHANNEL || undefined});
  try {
    await checkFeedback(browser);
    if (process.argv.includes('--feedback-only')) return;
    await checkMotion(browser, false);
    await checkMotion(browser, true);
    await check(browser, true);
    await check(browser, false);
    await checkStatic(browser, true);
    await checkStatic(browser, false);
  } finally {
    await browser.close();
  }
}
main().catch(error => { console.error(error); process.exitCode = 1; });
