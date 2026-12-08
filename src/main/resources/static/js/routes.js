// Route map: BFS, DFS, Dijkstra and Prim on the airport network, animated step by step. The server runs the algorithm
// (our own graph code) and sends every step; this file only draws them.
const Routes = {
  graph: null, result: null, step: 0, playing: false, timer: null,

  init() {
    Array.from($('rt-algos').children).forEach((b) => { b.onclick = () => this.start(b.dataset.algo); });
    $('rt-play').onclick = () => this.togglePlay();
    $('rt-step').onclick = () => { this.pause(); this.advance(); };
    $('rt-reset').onclick = () => this.reset();
    window.addEventListener('resize', () => { if (this.graph && !$('tab-routes').classList.contains('hidden')) this.draw(); });
  },

  /** Loads the network once and fills the airport lists. */
  async prepare() {
    if (this.graph) return;
    this.graph = await api.graph();
    const options = () => this.graph.airports.map((a) => { const o = el('option', a.code + ' - ' + a.city); o.value = a.code; return o; });
    $('rt-from').replaceChildren(...options());
    $('rt-to').replaceChildren(...options());
    $('rt-to').value = this.graph.airports[this.graph.airports.length - 1].code;
    $('rt-graph-info').textContent = this.graph.airports.length + ' airports, ' + this.graph.edges.length + ' routes';
    this.draw();
  },

  start(algorithm) {
    run(async () => {
      await this.prepare();
      const from = $('rt-from').value, to = $('rt-to').value;
      const r = await api.route(algorithm, from, algorithm === 'DIJKSTRA' ? to : null);
      this.result = r;
      this.step = 0;
      this.renderResult();
      this.renderSteps();
      this.draw();
      this.play();
      return null;
    });
  },

  play() {
    this.pause();
    this.playing = true;
    $('rt-play').textContent = 'Pause';
    this.timer = setInterval(() => this.advance(), 800);
  },

  pause() {
    this.playing = false;
    if (this.timer) clearInterval(this.timer);
    this.timer = null;
    $('rt-play').textContent = this.result && this.step >= this.result.steps.length - 1 ? 'Replay' : 'Play';
  },

  togglePlay() {
    if (!this.result) return;
    if (this.playing) { this.pause(); return; }
    if (this.step >= this.result.steps.length - 1) this.step = 0;
    this.play();
  },

  advance() {
    if (!this.result) return;
    if (this.step < this.result.steps.length - 1) this.step++;
    if (this.step >= this.result.steps.length - 1) this.pause();
    this.draw();
    this.markStep();
  },

  reset() {
    this.pause();
    this.result = null;
    this.step = 0;
    $('rt-banner').textContent = 'Pick an algorithm to run it on the network.';
    $('rt-result').className = 'route-result muted';
    $('rt-result').textContent = 'No run yet.';
    $('rt-steps').replaceChildren();
    $('rt-play').textContent = 'Play';
    this.draw();
  },

  label(a) { return a === 'DIJKSTRA' ? 'Dijkstra shortest route' : a === 'MST' ? "Prim's cheapest network" : a === 'BFS' ? 'Breadth-first search' : 'Depth-first search'; },

  renderResult() {
    const r = this.result, box = $('rt-result');
    box.className = 'route-result';
    box.replaceChildren(el('div', this.label(r.algorithm), 'detail-id'));
    box.append(el('div', r.from + (r.to ? ' to ' + r.to : ''), 'detail-route'));
    if (!r.found) {
      box.append(el('div', 'No route exists between these airports.', 'warn-line'));
    } else {
      box.append(el('div', r.path.join(' \u2192 '), 'route-path'));
      if (r.algorithm === 'DIJKSTRA' || r.algorithm === 'MST') box.append(el('div', r.totalKm + ' km total', 'route-km'));
      if (r.algorithm === 'MST') {
        box.append(el('div', r.spanningTree ? 'One spanning tree connects every airport.'
          : 'The network is disconnected: ' + r.componentCount + ' separate networks, so this is a minimum spanning forest.',
        r.spanningTree ? 'muted' : 'warn-line'));
      }
    }
  },

  renderSteps() {
    $('rt-steps').replaceChildren(...this.result.steps.map((s, i) => {
      const li = el('li', s.message, i === this.step ? 'current' : '');
      li.onclick = () => { this.pause(); this.step = i; this.draw(); this.markStep(); };
      return li;
    }));
    $('rt-banner').textContent = this.result.steps[0].message;
  },

  markStep() {
    Array.from($('rt-steps').children).forEach((li, i) => {
      li.classList.toggle('current', i === this.step);
      if (i === this.step && li.scrollIntoView) li.scrollIntoView({ block: 'nearest' });
    });
    if (this.result) $('rt-banner').textContent = this.result.steps[this.step].message;
  },

  draw() {
    if (!this.graph) return;
    const canvas = $('rt-canvas');
    const { ctx, w, h } = fitCanvas(canvas, 430);
    ctx.clearRect(0, 0, w, h);
    const pad = 54;
    const pos = this.graph.airports.map((a) => ({ x: pad + a.x * (w - 2 * pad), y: pad + a.y * (h - 2 * pad) }));
    const step = this.result ? this.result.steps[Math.min(this.step, this.result.steps.length - 1)] : null;
    const lit = new Set((step ? step.edges : []).map((e) => e[0] + '-' + e[1]));
    const isLast = this.result && this.step >= this.result.steps.length - 1;
    const pathEdges = new Set();
    if (isLast && this.result.algorithm === 'DIJKSTRA' && this.result.found) {
      const idx = this.result.path.map((c) => this.graph.airports.findIndex((a) => a.code === c));
      for (let i = 1; i < idx.length; i++) pathEdges.add(Math.min(idx[i - 1], idx[i]) + '-' + Math.max(idx[i - 1], idx[i]));
    }

    this.graph.edges.forEach((e) => {
      const a = pos[e.from], b = pos[e.to], key = e.from + '-' + e.to;
      const on = lit.has(key) || pathEdges.has(key);
      ctx.save();
      ctx.strokeStyle = on ? (pathEdges.has(key) ? COLORS.warn : COLORS.ok) : COLORS.line;
      ctx.lineWidth = on ? 3.5 : 1.5;
      if (on) { ctx.shadowColor = ctx.strokeStyle; ctx.shadowBlur = 12; }
      ctx.beginPath(); ctx.moveTo(a.x, a.y); ctx.lineTo(b.x, b.y); ctx.stroke();
      ctx.restore();
      ctx.fillStyle = on ? COLORS.text : COLORS.muted; ctx.font = '11px ui-monospace, Consolas, monospace'; ctx.textAlign = 'center';
      ctx.fillText(e.km + ' km', (a.x + b.x) / 2, (a.y + b.y) / 2 - 5);
    });

    this.graph.airports.forEach((a, i) => {
      const p = pos[i], visited = step && step.visited[i], current = step && step.current === i;
      ctx.save();
      ctx.shadowColor = current ? COLORS.accent : visited ? COLORS.ok : 'transparent'; ctx.shadowBlur = current || visited ? 16 : 0;
      ctx.fillStyle = current ? COLORS.accent : visited ? COLORS.ok : '#16233a';
      ctx.strokeStyle = current ? '#ffffff' : visited ? COLORS.ok : COLORS.line;
      ctx.lineWidth = 2;
      ctx.beginPath(); ctx.arc(p.x, p.y, 17, 0, Math.PI * 2); ctx.fill(); ctx.stroke();
      ctx.restore();
      ctx.fillStyle = visited || current ? '#04101c' : COLORS.text; ctx.font = '700 11px ui-monospace, Consolas, monospace'; ctx.textAlign = 'center';
      ctx.fillText(a.code, p.x, p.y + 4);
      ctx.fillStyle = COLORS.muted; ctx.font = '11px sans-serif'; ctx.fillText(a.city, p.x, p.y + 33);
    });
  },
};
