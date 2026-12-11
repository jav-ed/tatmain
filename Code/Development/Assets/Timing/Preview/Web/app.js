import {time} from './playback.js';
import {Recognition} from './recognition.js';
import {Player} from './player.js';

const $=selector=>document.querySelector(selector);
const hash=async raw=>Array.from(new Uint8Array(await crypto.subtle.digest('SHA-256',raw)),value=>value.toString(16).padStart(2,'0')).join('');
function fail(message){$('#feedback').textContent=message;$('#feedback').className='error';}

async function start(){
  const response=await fetch('manifest.json',{cache:'no-store'});
  if(!response.ok)throw new Error('The private preview manifest could not be loaded.');
  const manifest=await response.json();
  if(manifest.format!=='private-preview-files/v1'||manifest.approved_app_publication!==false)
    throw new Error('This page requires an explicitly unapproved private-preview manifest.');
  async function verified(name){
    const expected=manifest.files[name];
    if(!expected)throw new Error('The preview manifest is missing '+name);
    const result=await fetch(name,{cache:'no-store'});
    if(!result.ok)throw new Error('Could not load '+name);
    const raw=await result.arrayBuffer();
    if(raw.byteLength!==expected.bytes||await hash(raw)!==expected.sha256)throw new Error('Preview integrity mismatch: '+name);
    return raw;
  }
  const [bytes,sourceBytes]=await Promise.all([verified('data.json'),verified('arabic.txt')]);
  const decoder=new TextDecoder('utf-8',{fatal:true});const data=JSON.parse(decoder.decode(bytes));
  if(data.format!=='maidah-private-preview/v1'||data.manual_listening_approvals!==0||data.ayahs.length!==120
      ||await hash(sourceBytes)!==data.source.reference_sha256||!data.recognition.available)
    throw new Error('The original source identity or private review status differs from this preview.');
  if(data.ayahs.some((row,index)=>row.ayah!==index+1)||data.source.reciter!=='Raad Al-Kurdi')
    throw new Error('Unexpected reciter or ayah order; this preview requires its exact inspected recording.');
  const audio=$('#audio');let selected=1;let current=null;
  const player=new Player(audio,data,position=>{
    const active=data.ayahs.find(row=>row.inspection_start_ms!==null&&row.inspection_end_ms!==null
      &&row.inspection_start_ms<=position&&position<row.inspection_end_ms)?.ayah??null;
    if(active===current)return;current=active;
    $('#current').textContent=active===null?'Between draft intervals, or an unresolved passage.':`Playing ayah ${active} · draft timing`;
    if(active!==null&&$('#follow').checked)show(active);
  },fail);
  const recognition=new Recognition(data.recognition,player,fail);
  for(const row of data.ayahs){const option=new Option(String(row.ayah),String(row.ayah));$('#jump').add(option);}
  function show(number){
    selected=number;const row=data.ayahs[number-1];$('#jump').value=String(number);
    $('#heading').textContent=`Ayah ${number}`;
    // Decode the original byte span directly. Never assemble or normalize source words for display.
    $('#verse').textContent=decoder.decode(sourceBytes.slice(row.byte_start,row.byte_end));
    const start=row.inspection_start_ms,end=row.inspection_end_ms,complete=start!==null&&end!==null;
    $('#bounds').textContent=complete?`Agent-inspected draft: ${time(start)}–${time(end)}. Listening approval pending.`:'Draft start unresolved. The published reference below can help locate the passage.';
    $('#play-draft').disabled=!complete;$('#play-context').disabled=!complete;
    $('#previous').disabled=number===1;$('#next').disabled=number===120;
    recognition.show(start,end,row);
  }
  const act=callback=>()=>{const row=data.ayahs[selected-1];callback(row).catch(error=>fail(error.message));};
  $('#play-draft').addEventListener('click',act(row=>player.play(row.inspection_start_ms,row.inspection_end_ms)));
  $('#play-context').addEventListener('click',act(row=>player.play(Math.max(0,row.inspection_start_ms-2000),Math.min(data.source.duration_ms,row.inspection_end_ms+2000))));
  $('#play-reference').addEventListener('click',act(row=>player.play(row.publisher_start_ms,row.publisher_end_ms)));
  $('#jump').addEventListener('change',()=>{$('#follow').checked=false;show(Number($('#jump').value));});
  $('#previous').addEventListener('click',()=>{$('#follow').checked=false;show(selected-1);});
  $('#next').addEventListener('click',()=>{$('#follow').checked=false;show(selected+1);});
  $('#copyright').textContent=decoder.decode(sourceBytes.slice(data.copyright_byte_start));
  show(1);$('#loading').hidden=true;$('#workspace').hidden=false;
}

start().catch(error=>{$('#loading').hidden=true;$('#fatal').hidden=false;$('#fatal').textContent=error.message;});
