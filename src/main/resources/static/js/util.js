// Small helpers shared by every tab. Text always goes through textContent, never innerHTML.
const $ = (id) => {
  const node = document.getElementById(id);
  if (!node) {
    throw new Error('The page is missing the element #' + id + '. index.html does not match the scripts: copy the latest '
      + 'index.html, css and js files together, then press Ctrl+F5.');
  }
  return node;
};

function el(tag, text, cls) {
  const e = document.createElement(tag);
  if (text !== undefined && text !== null) e.textContent = String(text);
  if (cls) e.className = cls;
  return e;
}

// Canvas colours. They mirror the CSS variables in tower.css (canvas cannot read CSS variables cheaply).
const COLORS = {
  bg: '#050a13', panel: '#0e1a2e', line: 'rgba(130,175,255,0.16)', grid: 'rgba(130,175,255,0.10)',
  text: '#e6eefc', text2: '#a7b6d3', muted: '#6f819f',
  accent: '#22d3ee', ok: '#34f5a1', warn: '#ffc24d', danger: '#ff5470', vip: '#b58cff', blue: '#5aa2ff',
};

function priorityColor(p) {
  return p === 'EMERGENCY' ? COLORS.danger : p === 'VIP' ? COLORS.vip : p === 'CARGO' ? COLORS.muted : COLORS.accent;
}

function fuelColor(level) {
  return level === 'CRITICAL' ? COLORS.danger : level === 'LOW' ? COLORS.warn : COLORS.ok;
}

function phaseColor(phase) {
  switch (phase) {
    case 'HOLDING': case 'HOLDING_POINT': return COLORS.warn;
    case 'LANDING': case 'TAKEOFF': return COLORS.ok;
    case 'CANCELLED': return COLORS.danger;
    case 'LANDED': case 'DEPARTED': return COLORS.muted;
    default: return COLORS.accent;
  }
}

function phaseLabel(phase) {
  return String(phase).replace(/_/g, ' ').toLowerCase().replace(/^./, (c) => c.toUpperCase());
}

function modeLabel(mode) {
  return mode === 'ARRIVALS_ONLY' ? 'Arrivals only' : mode === 'DEPARTURES_ONLY' ? 'Departures only' : 'Arrivals + departures';
}

function fmtTime(m) { return 'T+' + m + 'm'; }

/** A small message that fades by itself and never blocks the page. kind is ok (default), warn or bad. */
function toast(message, kind) {
  const box = document.getElementById('toasts');
  if (!box) return;
  const t = el('div', message, 'toast toast-' + (kind || 'ok'));
  box.append(t);
  while (box.children.length > 4) box.removeChild(box.children[0]);
  setTimeout(() => { if (t.parentNode) t.parentNode.removeChild(t); }, 3800);
}

/** A flight as a small coloured chip: its ID, with the priority colour on the border. */
function flightChip(f, extra) {
  const c = el('span', f.id + (extra ? ' ' + extra : ''), 'qchip');
  c.style.borderColor = priorityColor(f.priority);
  c.title = f.airline + ', ' + f.origin + ' to ' + f.destination + ', ' + f.priority.toLowerCase() + ', fuel ' + f.fuelPercent + '%';
  return c;
}

/** A table cell with a glowing coloured dot followed by text. */
function statusCell(text, color) {
  const td = el('td');
  const dot = el('span', '', 'dot');
  dot.style.background = color;
  dot.style.color = color;
  td.append(dot, document.createTextNode(' ' + text));
  return td;
}

/** A small round status light: kind is ok, busy or closed. */
function led(kind) { return el('span', '', 'led led-' + kind); }

/** A rounded rectangle path (uses the native one when the browser has it). */
function roundRect(ctx, x, y, w, h, r) {
  const rr = Math.max(0, Math.min(r, w / 2, h / 2));
  ctx.beginPath();
  if (ctx.roundRect) { ctx.roundRect(x, y, w, h, rr); return; }
  ctx.moveTo(x + rr, y);
  ctx.arcTo(x + w, y, x + w, y + h, rr); ctx.arcTo(x + w, y + h, x, y + h, rr);
  ctx.arcTo(x, y + h, x, y, rr); ctx.arcTo(x, y, x + w, y, rr);
  ctx.closePath();
}

/** The runway graphic shared by the dashboard and the Runways tab. r is a RunwayView from the server. */
function runwayStrip(r) {
  const strip = el('div', undefined, 'runway-strip');
  if (!r.free) strip.append(el('span', r.flight.id + ' \u00b7 ' + r.flight.type.toLowerCase(), 'runway-flight'));
  else if (!r.available) strip.append(el('span', r.status === 'MAINTENANCE' ? 'Closed \u00b7 maintenance' : 'Closed \u00b7 ' + r.unavailableMinutes + ' min', 'runway-note'));
  else strip.append(el('span', 'Free', 'runway-note'));
  return strip;
}

/** Size a canvas to its CSS box and return a 2D context scaled to CSS pixels. */
function fitCanvas(canvas, heightFallback) {
  const dpr = window.devicePixelRatio || 1;
  const w = Math.max(200, canvas.clientWidth || canvas.parentNode.clientWidth || 600);
  const h = Math.max(120, canvas.clientHeight || heightFallback || 300);
  const pw = Math.round(w * dpr), ph = Math.round(h * dpr);
  if (canvas.width !== pw || canvas.height !== ph) {   // resizing clears the canvas, so only do it when the size changed
    canvas.width = pw;
    canvas.height = ph;
  }
  const ctx = canvas.getContext('2d');
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  return { ctx, w, h };
}
