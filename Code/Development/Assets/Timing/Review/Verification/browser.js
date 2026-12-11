async page => {
  page.setDefaultTimeout(15000);
  const assert = (condition, message) => { if (!condition) throw new Error(message); };
  const session = await page.evaluate(async () => (await fetch('/api/session')).json());
  assert(session.source.validation_mode === true, 'Browser writes require isolated validation mode.');
  const choose = async number => {
    await page.locator('#jump').selectOption(String(number));
    await page.waitForFunction(number => document.querySelector('#ayah-heading').textContent === `Ayah ${number} of 120`, number, {timeout:15000});
    await page.waitForFunction(() => !document.querySelector('#jump').disabled, null, {timeout:15000});
    const exact = await page.evaluate(async () => {
      const bytes = new Uint8Array(await (await fetch('/arabic')).arrayBuffer());
      const verse = document.querySelector('#verse');
      return verse.textContent === new TextDecoder('utf-8', {fatal:true}).decode(bytes.subarray(Number(verse.dataset.sourceStart), Number(verse.dataset.sourceEnd)));
    });
    assert(exact, 'Displayed Arabic differs from its original byte slice.');
  };
  const missing = session.ayahs.filter(row => row.candidate_start_ms === null && row.candidate_end_ms === null).slice(0,3).map(row => row.ayah);
  for (const number of missing) {
    await choose(number);
    await page.locator('#use-whisper').click();
    await page.waitForFunction(() => !document.querySelector('#waveform-label').textContent.includes('loading'), null, {timeout:15000});
    assert(await page.locator('#start').inputValue() === '', `Missing start was filled for ayah ${number}.`);
    assert(await page.locator('#end').inputValue() === '', `Missing end was filled for ayah ${number}.`);
    assert(await page.locator('#approve').isDisabled(), 'An unreviewed ayah became approvable.');
  }
  await choose(120);
  await choose(10);
  await page.locator('#use-reference').click();
  await page.waitForFunction(() => !document.querySelector('#waveform-label').textContent.includes('loading'), null, {timeout:15000});
  await page.locator('#reviewer').fill('Workflow verification');
  await page.locator('#reason').fill('Validation draft only. Browser playback and persistence checked; no content approval.');
  await page.locator('#play-context').click();
  await page.waitForFunction(() => document.querySelector('#audio').currentTime > 406.8, null, {timeout:15000});
  assert(await page.locator('#audio').evaluate(audio => audio.currentTime < 408.32), 'Context playback did not start before the selected ayah.');
  await page.locator('#audio').evaluate(audio => audio.pause());
  await page.locator('#play-selection').click();
  await page.waitForFunction(() => document.querySelector('#audio').currentTime > 410, null, {timeout:15000});
  await page.locator('#audio').evaluate(audio => audio.pause());
  await page.locator('#save-draft').click();
  await page.waitForFunction(() => document.querySelector('#feedback').textContent.startsWith('Draft saved.'), null, {timeout:15000});
  const saved = await page.evaluate(async () => (await (await fetch('/api/session')).json()).state);
  assert(saved.records['10'].status === 'draft' && saved.approved_count === 0, 'Playback or draft saving approved a review.');
  assert(saved.records['10'].listened_ranges_ms.length > 0, 'Actual browser playback was not retained.');
  assert(saved.records['10'].listened_fraction < .95, 'Short playback incorrectly counted as a complete ayah.');
  await page.reload();
  await page.locator('#workspace').waitFor({state:'visible'});
  await choose(10);
  assert((await page.locator('#reason').inputValue()).startsWith('Validation draft only.'), 'Draft did not survive reload.');
  assert(await page.locator('#start').inputValue() === '408.32', 'Saved draft start changed on reload.');
  assert(await page.locator('#approve').isDisabled() && await page.locator('#export').isDisabled(), 'Reload bypassed review gates.');
  const response = await page.request.get(new URL('/api/export', page.url()).href);
  assert(response.status() === 409, 'Isolated validation decisions became exportable.');
  return {missing_boundaries_stayed_empty:missing, exact_source_spans:true,
    actual_playback_ranges:saved.records['10'].listened_ranges_ms.length, context_audition:true,
    draft_survived_reload:true, approved:0, export_blocked:true};
}
