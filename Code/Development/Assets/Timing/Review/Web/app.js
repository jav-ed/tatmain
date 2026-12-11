import { Playback, time } from './playback.js';
import { Editor } from './editor.js';
import { Recognition } from './recognition.js';

const byId = id => document.getElementById(id);
let editor, selecting = false;

function error(message) {
  if (editor) editor.error(message);
  else { byId('fatal').hidden = false; byId('fatal-text').textContent = message; byId('loading').hidden = true; }
}

async function select(number) {
  if (selecting) return;
  selecting = true; navigation();
  try { await editor.select(number); } catch (problem) { error(problem.message); }
  finally { selecting = false; navigation(); }
}

function navigation() {
  if (!editor.row) return;
  const state = editor.state, selected = editor.row.ayah, filter = byId('filter').value;
  // Title, reciter and file name come from the verified source, so one player serves every surah.
  document.title = `${editor.source.title} · Timing review`;
  byId('surah-title').textContent = `${editor.source.title} timing review`;
  byId('reciter-line').textContent = `${editor.source.reciter} · Original recording and verified Arabic`;
  byId('progress').textContent = `${state.approved_count} of ${editor.source.ayah_count} approved`;
  byId('export').disabled = state.approved_count !== editor.source.ayah_count;
  byId('export-help').textContent = state.approved_count === editor.source.ayah_count ? 'Ready for strict export validation.' : `Complete ${editor.source.ayah_count - state.approved_count} more listening reviews to export.`;
  byId('jump').replaceChildren(); byId('ayah-list').replaceChildren();
  for (const row of editor.session.ayahs) {
    const status = state.records[String(row.ayah)]?.status || 'unreviewed';
    const attention = status === 'unresolved' || status !== 'approved' && (row.candidate_start_ms === null || row.candidate_end_ms === null);
    const label = status === 'approved' ? 'Approved' : status === 'draft' ? 'Draft' : attention ? 'Needs review' : 'Not reviewed';
    byId('jump').append(new Option(`Ayah ${row.ayah} · ${label}`, String(row.ayah)));
    if (filter === 'pending' && status === 'approved' || filter === 'approved' && status !== 'approved' || filter === 'unresolved' && !attention) continue;
    const button = document.createElement('button'); button.type = 'button';
    const title = document.createElement('span'); title.textContent = `Ayah ${row.ayah}`;
    const badge = document.createElement('small'); badge.textContent = label;
    button.append(title, badge); button.setAttribute('aria-current', String(selected === row.ayah));
    button.disabled = selecting || editor.busy;
    button.addEventListener('click', () => select(row.ayah)); byId('ayah-list').append(button);
  }
  byId('jump').value = String(selected);
  byId('jump').disabled = byId('filter').disabled = selecting || editor.busy;
  byId('previous').disabled = selecting || editor.busy || selected === 1;
  byId('next').disabled = selecting || editor.busy || selected === editor.source.ayah_count;
}

async function start() {
  const response = await fetch('/api/session'); const session = await response.json();
  if (!response.ok) throw new Error(session.error);
  const original = await fetch('/arabic'); if (!original.ok) throw new Error('The verified Arabic original could not be loaded.');
  const buffer = await original.arrayBuffer();
  const hash = [...new Uint8Array(await crypto.subtle.digest('SHA-256', buffer))].map(value => value.toString(16).padStart(2, '0')).join('');
  if (hash !== session.source.reference_sha256) throw new Error('The Arabic original failed its identity check. No text will be displayed.');
  const player = new Playback(byId('audio'), session.source.duration_ms,
    position => { byId('position').textContent = time(position); editor?.update(); },
    () => editor?.listened(), error);
  const recognized = await fetch('/api/recognition'); const recognitionData = await recognized.json();
  if (!recognized.ok) throw new Error(recognitionData.error);
  if (recognitionData.available !== session.source.raw_recognized_words_available || recognitionData.word_units.length !== session.source.recognized_word_count) throw new Error('Recognition evidence does not match this source session. Reload before reviewing.');
  const recognition = new Recognition(recognitionData,player,error);
  if (recognitionData.available) document.querySelector('.notice').textContent = 'Complete Whisper output is retained. Its recognized words are separate machine evidence; every ayah still needs review.';
  if (session.source.validation_mode === true) document.querySelector('.notice').textContent = 'Validation session: decisions are isolated from real reviews and cannot be exported.';
  editor = new Editor(session, new Uint8Array(buffer), player, navigation, async () => {
    const next = editor.session.ayahs.find(row => row.ayah > editor.row.ayah && editor.state.records[String(row.ayah)]?.status !== 'approved')
      || editor.session.ayahs.find(row => editor.state.records[String(row.ayah)]?.status !== 'approved');
    if (next) await select(next.ayah);
  }, recognition);
  byId('loading').hidden = true; byId('workspace').hidden = false;
  byId('jump').addEventListener('change', event => select(Number(event.target.value)));
  byId('filter').addEventListener('change', navigation);
  byId('previous').addEventListener('click', () => select(editor.row.ayah - 1));
  byId('next').addEventListener('click', () => select(editor.row.ayah + 1));
  byId('export').addEventListener('click', async () => {
    try {
      const result = await fetch('/api/export');
      if (!result.ok) throw new Error((await result.json()).error);
      const blob = await result.blob(), url = URL.createObjectURL(blob), link = document.createElement('a');
      link.href = url; link.download = `${String(editor.source.surah).padStart(3, '0')}.json`; link.click(); URL.revokeObjectURL(url);
      byId('feedback').textContent = 'Reviewed timing file exported. The immutable local pack and review provenance are also saved.';
    } catch (problem) { error(problem.message); }
  });
  const unfinished = session.ayahs.find(row => session.state.records[String(row.ayah)]?.status !== 'approved');
  await select(unfinished ? unfinished.ayah : 1);
}

byId('reload').addEventListener('click', () => location.reload());
start().catch(problem => error(problem.message));
