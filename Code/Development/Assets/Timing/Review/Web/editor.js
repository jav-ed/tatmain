import { coverage, time } from './playback.js';

const byId = id => document.getElementById(id);
const number = input => input.value === '' || !Number.isFinite(input.valueAsNumber) ? null : Math.round(input.valueAsNumber * 1000);

export class Editor {
  constructor(session, bytes, player, onChange, onNext, recognition) {
    this.session = session; this.bytes = bytes; this.player = player; this.onChange = onChange; this.onNext = onNext;
    this.row = null; this.dirty = false; this.fieldsDirty = false; this.busy = false;
    this.source = session.source; this.state = session.state;
    this.recognition = recognition; this.recognitionWindow = null;
    byId('use-inspection').hidden = !this.source.agent_text_review_available;
    byId('reviewer').value = localStorage.getItem('timing-reviewer') || '';
    for (const id of ['start', 'end', 'reviewer', 'reason', 'heard', 'text', 'edges', 'opening']) {
      byId(id).addEventListener('input', () => {
        this.dirty = true; this.fieldsDirty = true;
        if (id === 'start' || id === 'end') { this.origin = 'manual'; this.clearChecks(); }
        if (id === 'reviewer') localStorage.setItem('timing-reviewer', byId(id).value);
        this.update();
      });
      if (id === 'start' || id === 'end') byId(id).addEventListener('change', () => this.waveform().catch(error => this.error(error.message)));
    }
    const action = (id, fn) => byId(id).addEventListener('click', async () => {
      try { await fn(); } catch (error) { this.error(error.message); }
    });
    action('play-selection', () => this.player.play(this.start(), this.end()));
    action('play-context', () => this.player.play(Math.max(0, this.start() - 2000), Math.min(this.source.duration_ms, this.end() + 2000)));
    action('play-reference', () => this.player.play(this.row.publisher_start_ms, this.row.publisher_end_ms));
    action('play-opening', () => this.player.play(0, this.row.ayah === 1 && this.start() > 0 ? this.start() : this.session.ayahs[0].publisher_start_ms));
    action('set-start', () => this.setBound('start'));
    action('set-end', () => this.setBound('end'));
    action('use-whisper', () => this.use('whisper_candidate', this.row.candidate_start_ms, this.row.candidate_end_ms));
    action('use-inspection', () => this.use('agent_text_mapping', this.row.inspection_start_ms, this.row.inspection_end_ms));
    action('use-reference', () => this.use('publisher_reference', this.row.publisher_start_ms, this.row.publisher_end_ms));
    action('save-draft', () => this.save('draft'));
    action('unresolved', () => this.save('unresolved'));
    action('approve', async () => { await this.save('approved'); await this.onNext(); });
    byId('speed').addEventListener('change', event => { this.player.audio.playbackRate = Number(event.target.value); });
    window.addEventListener('beforeunload', event => {
      if (this.dirty) { event.preventDefault(); event.returnValue = ''; }
    });
  }

  start() { return number(byId('start')); }
  end() { return number(byId('end')); }
  clearChecks() { for (const id of ['heard', 'text', 'edges', 'opening']) byId(id).checked = false; }

  error(message) {
    byId('feedback').textContent = message; byId('feedback').className = 'error';
  }

  async select(number) {
    if (this.busy) return;
    this.player.audio.pause();
    if (this.row && this.dirty) await this.save('draft');
    this.row = this.session.ayahs[number - 1];
    const saved = this.state.records[String(number)];
    this.savedStatus = saved?.status || 'unreviewed';
    this.origin = saved ? saved.draft_origin : this.source.agent_text_review_available ? 'agent_text_mapping' : 'whisper_candidate';
    const start = saved ? saved.start_ms : this.source.agent_text_review_available ? this.row.inspection_start_ms : this.row.candidate_start_ms;
    const end = saved ? saved.end_ms : this.source.agent_text_review_available ? this.row.inspection_end_ms : this.row.candidate_end_ms;
    byId('start').value = start === null ? '' : String(start / 1000);
    byId('end').value = end === null ? '' : String(end / 1000);
    byId('start').max = byId('end').max = String(this.source.duration_ms / 1000);
    byId('reason').value = saved?.reason || '';
    this.player.ranges = saved ? saved.listened_ranges_ms.map(row => [...row]) : [];
    this.player.last = null; this.player.stopAt = null;
    this.clearChecks(); this.dirty = false; this.fieldsDirty = false;
    byId('feedback').textContent = ''; byId('feedback').className = '';
    byId('ayah-heading').textContent = `Ayah ${number} of ${this.source.ayah_count}`;
    byId('opening-check').hidden = number !== 1;
    byId('decision-help').textContent = number === 1
      ? 'Listen to the selection and the opening, add your name and note, and confirm all four checks.'
      : 'Listen, add your name and note, and confirm all three checks to approve.';
    // The only displayed Quran text is an exact byte slice of the checksum-verified original.
    const slice = this.bytes.subarray(this.row.byte_start, this.row.byte_end);
    byId('verse').textContent = new TextDecoder('utf-8', { fatal: true }).decode(slice);
    byId('verse').dataset.sourceStart = String(this.row.byte_start);
    byId('verse').dataset.sourceEnd = String(this.row.byte_end);
    this.update(); this.onChange(); await this.waveform();
  }

  async waveform() {
    const complete = this.start() !== null && this.end() !== null && this.end() > this.start();
    const start = Math.max(0, (complete ? this.start() : this.row.publisher_start_ms) - 2000);
    const end = Math.min(this.source.duration_ms, start + 180000, (complete ? this.end() : this.row.publisher_end_ms) + 2000);
    await this.player.waveform(start, end, complete ? 'Waveform around your selection' : 'Published reference waveform for locating this passage');
  }

  async use(origin, start, end) {
    this.player.audio.pause(); this.origin = origin;
    byId('start').value = start === null ? '' : String(start / 1000);
    byId('end').value = end === null ? '' : String(end / 1000);
    this.clearChecks(); this.dirty = true; this.fieldsDirty = true; this.update();
    await this.waveform();
  }

  setBound(id) {
    byId(id).value = (Math.round(this.player.audio.currentTime * 1000) / 1000).toFixed(3);
    this.origin = 'manual'; this.clearChecks(); this.dirty = true; this.fieldsDirty = true;
    this.update(); this.waveform().catch(error => this.error(error.message));
  }

  listened() {
    if (!this.row) return;
    if (this.savedStatus !== 'approved' || this.fieldsDirty) this.dirty = true;
    this.update();
  }

  update() {
    if (!this.row) return;
    const start = this.start(), end = this.end(), valid = start !== null && end !== null && 0 <= start && start < end && end <= this.source.duration_ms && byId('start').validity.valid && byId('end').validity.valid;
    const fraction = coverage(this.player.ranges, start, end);
    if (this.origin === 'agent_text_mapping') byId('candidate-info').textContent = start === null || end === null
      ? 'The text inspection could not establish both boundaries. Missing values remain empty and need listening.'
      : 'Draft from recorded text/alignment inspection. The original words and model evidence were compared; listening approval is still required.';
    else if (this.origin === 'whisper_candidate') byId('candidate-info').textContent = this.row.candidate_start_ms === null || this.row.candidate_end_ms === null
      ? 'Whisper has no direct complete interval for this ayah. Locate it by listening; missing boundaries remain empty.'
      : 'Whisper proposes both boundaries. Listen and adjust them before approving.';
    else byId('candidate-info').textContent = this.origin === 'publisher_reference' ? 'Published locating reference copied as an unapproved draft.' : 'Manually adjusted draft. Listen and confirm before approval.';
    const opening = this.row.ayah !== 1 || byId('opening').checked && (start === 0 || coverage(this.player.ranges, 0, start) >= .95);
    const checks = ['heard', 'text', 'edges'].every(id => byId(id).checked) && opening;
    const named = byId('reviewer').value.trim().length >= 2, noted = byId('reason').value.trim().length >= 3;
    byId('approve').disabled = this.busy || !valid || fraction < .95 || !checks || !named || !noted;
    byId('coverage').textContent = valid ? `${Math.min(100, Math.floor(fraction * 100))}% of this selection has played. Confirm actual listening below.` : 'Choose both boundaries, then listen to the complete selection.';
    byId('review-status').textContent = this.dirty ? 'Unsaved draft' : ({ approved: 'Approved', draft: 'Draft saved', unresolved: 'Needs attention', unreviewed: 'Not reviewed' }[this.savedStatus]);
    byId('play-selection').disabled = byId('play-context').disabled = !valid || this.busy;
    for (const id of ['save-draft', 'unresolved', 'use-whisper', 'use-reference','use-inspection']) byId(id).disabled = this.busy;
    for (const id of ['start', 'end', 'set-start', 'set-end', 'reviewer', 'reason', 'heard', 'text', 'edges', 'opening']) byId(id).disabled = this.busy;
    this.player.selection = [start, end]; this.player.draw();
    const window = `${this.row.ayah}:${start}:${end}`;
    if (window !== this.recognitionWindow) { this.recognitionWindow = window; this.recognition.show(start,end,this.row); }
  }

  async save(status) {
    if (this.busy) return;
    if (!byId('start').validity.valid || !byId('end').validity.valid) throw new Error('Enter valid times in seconds, with at most three decimal places.');
    if (status === 'draft' && this.savedStatus === 'approved' && !this.fieldsDirty) { this.dirty = false; return; }
    this.player.audio.pause(); this.busy = true; this.update(); this.onChange();
    byId('feedback').className = ''; byId('feedback').textContent = 'Saving your decision…';
    try {
      const response = await fetch('/api/review', {
        method: 'POST', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ session_id: this.source.session_id, expected_revision: this.state.revision,
          ayah: this.row.ayah, status, start_ms: this.start(), end_ms: this.end(),
          reviewer: byId('reviewer').value, reason: byId('reason').value,
          checks: Object.fromEntries(['heard', 'text', 'edges', 'opening'].map(id => [id, byId(id).checked])),
          listened_ranges_ms: this.player.ranges, draft_origin: this.origin }),
      });
      const data = await response.json(); if (!response.ok) throw new Error(data.error);
      this.state = data.state; this.savedStatus = status; this.dirty = false; this.fieldsDirty = false;
      byId('feedback').textContent = status === 'approved' ? 'Ayah approved. Your review is saved.' : status === 'unresolved' ? 'Saved as unresolved. Export remains blocked.' : 'Draft saved. This ayah is not approved.';
      this.onChange();
    } finally { this.busy = false; this.update(); this.onChange(); }
  }
}
