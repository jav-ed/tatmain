export function time(ms) {
  const value = Math.max(0, Math.round(ms));
  return `${Math.floor(value / 60000)}:${String(Math.floor(value / 1000) % 60).padStart(2, '0')}.${String(value % 1000).padStart(3, '0')}`;
}

export function merged(ranges) {
  const result = [];
  for (const [start, end] of [...ranges].sort((a, b) => a[0] - b[0])) {
    if (result.length && start <= result.at(-1)[1]) result.at(-1)[1] = Math.max(end, result.at(-1)[1]);
    else result.push([start, end]);
  }
  return result;
}

export function coverage(ranges, start, end) {
  if (start === null || end === null || start >= end) return 0;
  const clipped = ranges.map(([a, b]) => [Math.max(a, start), Math.min(b, end)]).filter(([a, b]) => a < b);
  return merged(clipped).reduce((sum, [a, b]) => sum + b - a, 0) / (end - start);
}

export class Playback {
  constructor(audio, duration, onTick, onListen, onError) {
    this.audio = audio; this.duration = duration; this.onTick = onTick; this.onListen = onListen;
    this.ranges = []; this.stopAt = null; this.last = null; this.wave = null; this.selection = [null, null];
    this.canvas = document.querySelector('#waveform');
    audio.addEventListener('play', () => { this.last = Math.round(audio.currentTime * 1000); });
    audio.addEventListener('seeking', () => { this.last = null; });
    audio.addEventListener('pause', () => { this.last = null; });
    audio.addEventListener('error', () => onError('The original recording could not be played. Reload and check the local review server.'));
    audio.addEventListener('timeupdate', () => {
      const position = Math.min(duration, Math.round(audio.currentTime * 1000));
      // A seek or a background-throttled gap is not evidence that the intervening audio was heard.
      if (!audio.paused && this.last !== null && position > this.last && position - this.last <= 2000) {
        this.ranges = merged([...this.ranges, [this.last, position]]); onListen();
      }
      this.last = audio.paused ? null : position;
      if (this.stopAt !== null && position >= this.stopAt) { audio.pause(); this.stopAt = null; }
      onTick(position); this.draw();
    });
    this.canvas.addEventListener('click', event => {
      if (!this.wave) return;
      const bounds = this.canvas.getBoundingClientRect();
      audio.currentTime = (this.wave.start_ms + (event.clientX - bounds.left) / bounds.width * (this.wave.end_ms - this.wave.start_ms)) / 1000;
    });
    new ResizeObserver(() => this.draw()).observe(this.canvas);
    matchMedia('(prefers-color-scheme: dark)').addEventListener('change', () => requestAnimationFrame(() => this.draw()));
  }

  async play(start, end) {
    if (start === null || end === null || !(0 <= start && start < end && end <= this.duration)) throw new Error('Choose a complete, valid start and end before playing the selection.');
    this.audio.pause(); this.audio.currentTime = start / 1000; this.stopAt = end;
    await this.audio.play();
  }

  async waveform(start, end, label) {
    this.request?.abort(); this.request = new AbortController();
    document.querySelector('#waveform-label').textContent = 'Bismillah, loading the waveform…';
    try {
      const response = await fetch(`/api/waveform?start=${start}&end=${end}`, { signal: this.request.signal });
      const data = await response.json(); if (!response.ok) throw new Error(data.error);
      this.wave = data;
      document.querySelector('#waveform-label').textContent = label;
      document.querySelector('#wave-start').textContent = time(data.start_ms);
      document.querySelector('#wave-end').textContent = time(data.end_ms);
      this.draw();
    } catch (error) { if (error.name !== 'AbortError') throw error; }
  }

  draw() {
    const width = this.canvas.clientWidth, height = 150, ratio = devicePixelRatio || 1;
    if (!width || !this.wave) return;
    if (this.canvas.width !== Math.round(width * ratio)) this.canvas.width = Math.round(width * ratio);
    if (this.canvas.height !== Math.round(height * ratio)) this.canvas.height = Math.round(height * ratio);
    const ctx = this.canvas.getContext('2d'); ctx.setTransform(ratio, 0, 0, ratio, 0, 0); ctx.clearRect(0, 0, width, height);
    const css = getComputedStyle(document.documentElement), wave = this.wave;
    ctx.strokeStyle = css.getPropertyValue('--muted'); ctx.lineWidth = 1;
    ctx.beginPath();
    wave.peaks.forEach((peak, index) => {
      const x = index / wave.peaks.length * width, size = Math.max(1, peak * height * .45);
      ctx.moveTo(x, height / 2 - size); ctx.lineTo(x, height / 2 + size);
    }); ctx.stroke();
    const mark = (ms, color, line) => {
      if (ms === null || ms < wave.start_ms || ms > wave.end_ms) return;
      const x = (ms - wave.start_ms) / (wave.end_ms - wave.start_ms) * width;
      ctx.strokeStyle = css.getPropertyValue(color); ctx.lineWidth = line;
      ctx.beginPath(); ctx.moveTo(x, 4); ctx.lineTo(x, height - 4); ctx.stroke();
    };
    this.selection.forEach(value => mark(value, '--accent', 2));
    mark(Math.round(this.audio.currentTime * 1000), '--position', 2);
  }
}
