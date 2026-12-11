async page => {
  await page.locator('#workspace').waitFor({state:'visible'});
  await page.waitForFunction(() => !document.querySelector('#jump').disabled, null, {timeout:15000});
  const captures = [];
  const folder = 'Scratch/Screenshots/Timing_Review_' + new Date().toISOString().slice(0,10).replaceAll('-','');
  for (const [name, width, height, scheme] of [
    ['desktop_light', 1400, 1000, 'light'], ['desktop_dark', 1400, 1000, 'dark'],
    ['phone_light', 375, 812, 'light'], ['phone_dark', 375, 812, 'dark'],
  ]) {
    await page.setViewportSize({width,height});
    // Capture settled styles, not a frame inside a color transition after theme emulation.
    await page.emulateMedia({colorScheme:scheme, reducedMotion:'reduce'});
    await page.evaluate(() => new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve))));
    const overflow = await page.evaluate(() => document.documentElement.scrollWidth > innerWidth);
    if (overflow) throw new Error(name + ' has horizontal overflow');
    await page.screenshot({path:`${folder}/${name}.png`,fullPage:true});
    const colors = await page.locator('#play-reference').evaluate(button => {
      const css = getComputedStyle(button);
      return {background:css.backgroundColor, text:css.color};
    });
    captures.push({name,width,scheme,horizontal_overflow:false,colors});
  }
  return {captures,progress:await page.locator('#progress').innerText(),
    missing_start:await page.locator('#start').inputValue() === '',
    legacy_warning_visible:await page.locator('.notice').isVisible()};
}
