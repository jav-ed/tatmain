import { time } from './playback.js';

export class Recognition {
  constructor(data, player, onError) {
    this.data = data; this.player = player; this.onError = onError;
    document.querySelector('#recognition').hidden = !data.available;
    document.querySelector('#recognition-title').textContent = `Whisper recognition for review · ${data.word_units.length} words retained`;
  }

  show(start, end, row) {
    if (!this.data.available) return;
    const complete = start !== null && end !== null && 0 <= start && start < end;
    const from = Math.max(0, (complete ? start : row.publisher_start_ms) - 2000);
    const to = (complete ? end : row.publisher_end_ms) + 2000;
    const words = this.data.word_units.filter(word => word.start_ms < to && word.end_ms >= from);
    const window = complete ? 'your selection with 2 s context' : 'the published locating reference with 2 s context';
    document.querySelector('#recognition-scope').textContent = `${words.length} model words near ${window}, ${time(from)}–${time(to)}. This window does not establish an ayah match.`;
    const container = document.querySelector('#recognized-words'); container.replaceChildren();
    for (const word of words) {
      const button = document.createElement('button'); button.type = 'button';
      // Preserve returned model strings exactly, including whitespace. Canonical source display is independent.
      button.textContent = word.word; button.dataset.observation = String(word.index);
      button.title = `${time(word.start_ms)}–${time(word.end_ms)}`;
      button.disabled = !word.interval_valid;
      button.addEventListener('click', () => this.player.play(word.start_ms,word.end_ms).catch(error => this.onError(error.message)));
      container.append(button);
    }
    if (!words.length) document.querySelector('#recognition-scope').textContent += ' No returned model words overlap this window.';
  }
}
