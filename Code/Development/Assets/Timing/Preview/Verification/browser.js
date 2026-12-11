async page => {
  // This live browser check protects the exact-source and unapproved-preview boundaries; it creates no review decisions.
  await page.locator('#workspace').waitFor({state:'visible'});
  const origin=new URL(page.url()).origin;
  const data=await (await page.request.get(origin+'/data.json')).json();
  const raw=await (await page.request.get(origin+'/arabic.txt')).body();
  for(const number of [1,2,65,120]){
    await page.locator('#jump').selectOption(String(number));
    const row=data.ayahs[number-1];
    if(await page.locator('#verse').textContent()!==raw.subarray(row.byte_start,row.byte_end).toString('utf8'))
      throw new Error('Original source bytes changed at ayah '+number);
    if(await page.locator('#play-draft').isDisabled()!==[1,65].includes(number))
      throw new Error('Unresolved draft behavior changed at ayah '+number);
  }
  await page.locator('#jump').selectOption('2');
  await page.locator('#recognition summary').click();
  const expected=data.recognition.word_units.find(word=>word.start_ms<data.ayahs[1].inspection_end_ms+2000&&word.end_ms>=data.ayahs[1].inspection_start_ms-2000);
  if(await page.locator(`#recognized-words button[data-observation="${expected.index}"]`).textContent()!==expected.word)
    throw new Error('Displayed recognition differs from the retained machine string');
  await page.locator('#recognition summary').click();
  await page.locator('#play-draft').click();
  await page.waitForFunction(()=>!document.querySelector('#audio').paused&&document.querySelector('#audio').currentTime>0,null,{timeout:45000});
  const before=await page.locator('#audio').evaluate(audio=>audio.currentTime);
  await page.waitForFunction(start=>document.querySelector('#audio').currentTime>start+.8,before,{timeout:10000});
  const streamed=await page.locator('#audio').evaluate(audio=>({src:audio.currentSrc,seconds:audio.currentTime,duration:audio.duration}));
  if(streamed.src!==data.audio.url)throw new Error('Audio did not stream directly from the verified provider');
  await page.locator('#audio').evaluate(audio=>audio.pause());
  const captures=[];
  for(const [name,width,height,scheme] of [['desktop_light',1400,1000,'light'],['desktop_dark',1400,1000,'dark'],['phone_light',375,812,'light'],['phone_dark',375,812,'dark']]){
    await page.setViewportSize({width,height});
    await page.emulateMedia({colorScheme:scheme,reducedMotion:'reduce'});
    await page.evaluate(()=>new Promise(resolve=>requestAnimationFrame(()=>requestAnimationFrame(resolve))));
    if(await page.evaluate(()=>document.documentElement.scrollWidth>innerWidth))throw new Error(name+' overflows');
    const path=`Scratch/Screenshots/Timing_Preview_20261029/${name}.png`;
    await page.screenshot({path,fullPage:true});captures.push({name,width,path,overflow:false});
  }
  await page.route('**/data.json',async route=>{
    const response=await route.fetch();await route.fulfill({response,body:JSON.stringify({format:'changed-data'})});
  });
  await page.reload();await page.locator('#fatal').waitFor({state:'visible'});
  if(!(await page.locator('#fatal').textContent()).includes('integrity mismatch'))throw new Error('Changed preview data was not refused');
  await page.unroute('**/data.json');await page.reload();await page.locator('#workspace').waitFor({state:'visible'});
  return {source_byte_slices_exact:true,unresolved_starts_preserved:[1,65],recognition_string_exact:true,
    provider_stream:streamed,changed_data_refused:true,listening_approvals:0,captures};
}
