// Entry point: tabs, polling, the dashboard tab, keyboard shortcuts and the top-bar buttons.
// Bump UI_VERSION here AND in the ui-version meta tag of index.html (and the ?v= on the css/js links) whenever an element id changes.
const UI_VERSION = '2.2';
(function checkPageVersion() {
  const meta = document.querySelector('meta[name="ui-version"]');
  if (!meta || meta.content !== UI_VERSION) {
    const banner = document.getElementById('banner');
    if (banner) {
      banner.textContent = 'index.html is out of date for these scripts (expected UI ' + UI_VERSION + '). Copy the latest index.html, '
        + 'css and js files together, then press Ctrl+F5.';
      banner.classList.remove('hidden');
    }
  }
})();

const TABS = ['dashboard', 'radar', 'flights', 'queues', 'schedule', 'routes', 'runways', 'emergency', 'analytics'];
let currentTab = 'dashboard';
let autoOn = false;
let polling = false;
let logFilter = '';
let lastLogs = [];
let errorSource = null;
let errorTimer = null;

/** source 'action' (a button the user pressed) stays for a few seconds; background refresh errors clear themselves. */
function showError(message, source) {
  const b = $('banner');
  b.textContent = message || '';
  b.classList.toggle('hidden', !message);
  errorSource = message ? (source || 'poll') : null;
  if (errorTimer) clearTimeout(errorTimer);
  if (message && source === 'action') {
    toast(message, 'bad');
    errorTimer = setTimeout(() => { if (errorSource === 'action') showError(''); }, 7000);
  }
}

function tile(label, value, color) {
  const t = el('div', undefined, 'tile tile-' + color);
  t.append(el('div', value, 'tile-value'), el('div', label, 'tile-label'));
  return t;
}

/** Alert colour: emergencies and critical fuel are red, closures and warnings amber, the rest informational. */
function alertClass(text) {
  return /emergency|critical/i.test(text) ? 'alert-danger' : /closed|unavailable|fuel/i.test(text) ? 'alert-warn' : 'alert-info';
}

function renderAlerts(alerts) {
  $('alerts').replaceChildren(...alerts.map((a) => el('span', a, 'alert-chip ' + alertClass(a))));
}

function renderAirfield(s) {
  $('runways').replaceChildren(...s.runways.map((r) => {
    const row = el('div', undefined, 'runway' + (r.free ? '' : ' busy') + (r.available ? '' : ' closed'));
    const name = el('div');
    name.append(el('div', 'RWY-' + r.number, 'runway-name'), el('div', modeLabel(r.mode), 'runway-mode'));
    const side = el('div', undefined, 'runway-side');
    side.append(led(!r.available ? 'closed' : r.free ? 'ok' : 'busy'),
      document.createTextNode(!r.available ? 'Closed' : r.free ? 'Free' : r.minutesLeft + ' min left'));
    row.append(name, runwayStrip(r), side);
    return row;
  }));
  $('gates').replaceChildren(...s.gates.map((g) => {
    const box = el('div', undefined, 'gate' + (g.free ? '' : ' busy'));
    const head = el('div', undefined, 'gate-head');
    head.append(el('span', 'Gate ' + g.name), led(g.free ? 'ok' : 'busy'));
    box.append(head, el('div', g.free ? 'Free' : g.flight.id + ' \u00b7 ' + g.minutesLeft + 'm', 'gate-body'));
    return box;
  }));
}

function renderDashboard(s) {
  const st = s.stats;
  $('tiles').replaceChildren(
    tile('Waiting', st.waiting, 'amber'), tile('Completed', st.completed, 'green'),
    tile('Average delay', st.averageDelay.toFixed(1) + ' min', 'cyan'), tile('Emergencies', st.emergencies, 'red'),
    tile('Runways busy', st.busyRunways + ' / ' + st.runways, 'violet'), tile('Gates busy', st.busyGates + ' / ' + st.gates, 'blue'));
  renderAirfield(s);

  const rows = [
    ['Total flights', st.totalFlights], ['Waiting', st.waiting], ['Completed', st.completed], ['Cancelled', st.cancelled],
    ['Emergencies', st.emergencies], ['Average delay', st.averageDelay.toFixed(1) + ' min'],
    ['Runway utilisation', Math.round(st.runwayUtilisation * 100) + '%'], ['Gate occupancy', Math.round(st.gateOccupancy * 100) + '%'],
    ['Undo steps', st.undoSteps],
  ];
  $('stats').replaceChildren(...rows.flatMap(([k, v]) => [el('dt', k), el('dd', String(v))]));

  $('waiting').replaceChildren(...s.waiting.map((f) => {
    const tr = el('tr', undefined, 'clickable');
    tr.append(el('td', f.id, 'mono pri-' + f.priority), el('td', f.airline), el('td', f.origin + ' \u2192 ' + f.destination), el('td', f.type),
      el('td', f.priority, 'pri-' + f.priority), el('td', f.fuelPercent + '%', 'mono'), el('td', fmtTime(f.scheduledTime), 'mono'), el('td', f.status));
    tr.onclick = () => { showTab('radar'); Radar.select(f.id); };
    return tr;
  }));
  if (s.waiting.length === 0) $('waiting').append(rowMessage('No flights waiting', 8));
  lastLogs = s.recentLogs;
  if (!logFilter) {
    renderLog(s.recentLogs);
    $('log-count').textContent = s.recentLogs.length + ' latest';
  }
}

function renderLog(lines) {
  $('log').replaceChildren(...lines.map((line) => el('li', line, /EMERGENCY|ALERT|FUEL/.test(line) ? 'alert' : undefined)));
  if (lines.length === 0) $('log').append(el('li', 'No log entries match', 'muted'));
}

/** With a filter the server searches the whole log (up to 500 entries). */
async function refreshLog() {
  if (!logFilter) { renderLog(lastLogs); $('log-count').textContent = lastLogs.length + ' latest'; return; }
  const v = await api.log(logFilter);
  renderLog(v.entries);
  $('log-count').textContent = v.shown + ' of ' + v.total;
}

function renderState(s) {
  // top bar first, so the clock and the Auto run state are always right even if a later section fails to draw
  autoOn = s.autoRun;
  $('clock').textContent = fmtTime(s.clockMinutes);
  const auto = $('btn-auto');
  auto.textContent = 'Auto run: ' + (s.autoRun ? 'on' : 'off');
  auto.classList.toggle('on', s.autoRun);
  $('btn-undo').disabled = !s.canUndo;
  $('btn-undo').title = s.canUndo ? 'Undo: ' + s.undoDescription : 'Nothing to undo';
  $('live-dot').classList.toggle('on', s.autoRun);
  renderAlerts(s.alerts);
  renderDashboard(s);
  Runways.render(s, run);
  Emergency.suggest(s.waiting);
}

/** Loads the data of the visible tab. The dashboard needs nothing beyond the state. */
async function refreshTab() {
  switch (currentTab) {
    case 'radar': Radar.update(await api.radar()); break;
    case 'flights': await Flights.refresh(); break;
    case 'queues': Queues.update(await api.queues()); break;
    case 'schedule': Timeline.update(await api.timeline()); Schedule.update(await api.bst(Schedule.order)); break;
    case 'routes': await Routes.prepare(); break;
    case 'emergency': Emergency.update(await api.emergencies()); break;
    case 'analytics': Analytics.update(await api.analytics()); break;
    case 'timeline': Timeline.update(await api.timeline()); break;
    default: break;
  }
}

async function poll() {
  if (polling) return;
  polling = true;
  try {
    renderState(await api.state());
    if (logFilter) await refreshLog();
    await refreshTab();
    if (errorSource === 'poll') showError('');
  } catch (e) {
    showError(e.message);
  } finally {
    polling = false;
  }
}

/** Runs a user action (a button), redraws with the answer, and shows any server error in the banner. */
async function run(action) {
  try {
    const result = await action();
    if (result && result.runways) renderState(result);
    if (result && result.message) toast(result.message);
    if (logFilter) await refreshLog();
    await refreshTab();
    showError('');
  } catch (e) {
    showError(e.message, 'action');
  }
}

function showTab(name) {
  if (TABS.indexOf(name) < 0) name = 'dashboard';
  currentTab = name;
  TABS.forEach((t) => $('tab-' + t).classList.toggle('hidden', t !== name));
  document.querySelectorAll('#tabs .tab').forEach((b) => {
    const on = b.dataset.tab === name;
    b.classList.toggle('active', on);
    b.setAttribute('aria-selected', on ? 'true' : 'false');
  });
  window.location.hash = name === 'dashboard' ? '' : name;
  refreshTab().catch((e) => showError(e.message));
}

/** Connects every button and starts every tab. All of it is inside one guarded block, so a page that does not match the scripts reports one clear message. */
function start() {
  document.querySelectorAll('#tabs .tab').forEach((b) => { b.onclick = () => showTab(b.dataset.tab); });
  // keys 1 to 9 switch tabs (not while typing in a field)
  document.addEventListener('keydown', (e) => {
    const tag = e.target && e.target.tagName;
    if (tag === 'INPUT' || tag === 'SELECT' || tag === 'TEXTAREA' || e.ctrlKey || e.metaKey || e.altKey) return;
    const i = parseInt(e.key, 10);
    if (i >= 1 && i <= TABS.length) showTab(TABS[i - 1]);
  });
  $('log-filter').oninput = (e) => { logFilter = e.target.value.trim(); refreshLog().catch((err) => showError(err.message, 'action')); };
  $('btn-tick').onclick = () => run(api.tick);
  $('btn-auto').onclick = () => run(() => api.auto(!autoOn));
  $('btn-undo').onclick = () => run(api.undo);
  $('btn-reset').onclick = () => { if (confirm('Start a new tower? All current flights are lost.')) run(api.reset); };

  Radar.init();
  Flights.init();
  Timeline.init();
  Schedule.init();
  Routes.init();
  Queues.setRun(run);
  Emergency.init(run);
  showTab(window.location.hash.replace('#', '') || 'dashboard');
  poll();
  setInterval(poll, 1000);
}

try {
  start();
} catch (e) {
  showError(e.message);   // a page/script mismatch is reported clearly instead of leaving a half-started page
}
