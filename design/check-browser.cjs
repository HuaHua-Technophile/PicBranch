const assert = require('node:assert/strict');
const path = require('node:path');
const { pathToFileURL } = require('node:url');
const { chromium } = require('playwright');

async function checkJournal(page, device) {
  await page.locator('button[data-scheme=journal]').click();
  await page.locator(`button[data-device=${device}]`).click();
  await page.waitForFunction(device => document.querySelector('.shell').dataset.device === device, device);
  const scroll = page.locator('.stage .scroll.diary');
  const heading = scroll.locator('[data-year-heading="2004"]');
  await page.locator('button[data-action=year][data-year="2004"]').click();
  const offset = Math.abs((await heading.boundingBox()).y - (await scroll.boundingBox()).y);
  assert.ok(offset < 2, `${device} year heading is ${offset}px from the viewport top`);

  await page.locator('button[data-action=year][data-year="2026"]').click();
  await scroll.locator('[data-action=open]').first().click();
  for (let step = 0; step < 7; step++) await page.keyboard.press('ArrowRight');
  await page.keyboard.press('Escape');
  await scroll.waitFor();
  await page.waitForFunction(() => !!document.activeElement?.dataset.id);
  const selected = page.locator('.stage .scroll :focus');
  const box = await selected.boundingBox();
  const viewport = await scroll.boundingBox();
  assert.ok(box && box.y >= viewport.y - 2 && box.y + box.height <= viewport.y + viewport.height + 2,
    `${device} selected photo must be visible after returning from the viewer`);
}

async function main() {
  const browser = await chromium.launch({ channel: process.env.BROWSER_CHANNEL || 'chrome' });
  try {
    for (const width of [320, 360, 768, 1440]) {
      const page = await browser.newPage({ viewport: { width, height: 850 }, reducedMotion: 'reduce' });
      const errors = [];
      page.on('pageerror', error => errors.push(error.message));
      await page.goto(pathToFileURL(path.join(__dirname, 'index.html')).href);
      for (const device of ['phone', 'tablet']) {
        await checkJournal(page, device);
        assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1), true);
      }
      assert.deepEqual(errors, []);
      await page.close();
      console.log(`Prototype ${width}px phone/tablet navigation OK`);
    }
  } finally {
    await browser.close();
  }
}

main().catch(error => { console.error(error); process.exitCode = 1; });
