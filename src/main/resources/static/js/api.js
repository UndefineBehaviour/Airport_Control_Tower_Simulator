// Thin wrapper around fetch. Every call returns parsed JSON or throws an Error with the server's message.
const api = {
  async call(method, url, body) {
    const options = { method };
    if (body !== undefined) {
      options.headers = { 'Content-Type': 'application/json' };
      options.body = JSON.stringify(body);
    }
    let res;
    try {
      res = await fetch(url, options);
    } catch (e) {
      throw new Error('Cannot reach the server');
    }
    const data = await res.json().catch(() => ({}));
    if (!res.ok) throw new Error(data.message || ('Request failed (' + res.status + ')'));
    return data;
  },
  // simulation
  state: () => api.call('GET', '/api/sim/state'),
  tick: () => api.call('POST', '/api/sim/tick'),
  auto: (enabled) => api.call('POST', '/api/sim/auto?enabled=' + enabled),
  emergency: (id, category) => api.call('POST', '/api/sim/emergency/' + encodeURIComponent(id) + '?category=' + encodeURIComponent(category || 'GENERAL')),
  undo: () => api.call('POST', '/api/sim/undo'),
  reset: () => api.call('POST', '/api/sim/reset'),
  // flights
  radar: () => api.call('GET', '/api/radar'),
  flights: () => api.call('GET', '/api/flights'),
  flight: (id) => api.call('GET', '/api/flights/' + encodeURIComponent(id)),
  addFlight: (body) => api.call('POST', '/api/flights', body),
  addRandom: () => api.call('POST', '/api/flights/random'),
  cancelFlight: (id) => api.call('POST', '/api/flights/' + encodeURIComponent(id) + '/cancel'),
  removeFlight: (id) => api.call('DELETE', '/api/flights/' + encodeURIComponent(id)),
  search: (mode, q) => api.call('GET', '/api/flights/search?mode=' + encodeURIComponent(mode) + '&q=' + encodeURIComponent(q)),
  sorted: (field, algorithm) => api.call('GET', '/api/flights/sorted?field=' + field + '&algorithm=' + algorithm),
  hashTable: () => api.call('GET', '/api/flights/hash-table'),
  // queues, schedule, log
  queues: () => api.call('GET', '/api/queues'),
  historyBack: () => api.call('POST', '/api/queues/history/back'),
  historyForward: () => api.call('POST', '/api/queues/history/forward'),
  log: (filter) => api.call('GET', '/api/log?filter=' + encodeURIComponent(filter)),
  bst: (order) => api.call('GET', '/api/schedule/bst?order=' + order),
  timeline: () => api.call('GET', '/api/schedule/timeline'),
  // routes
  graph: () => api.call('GET', '/api/routes/graph'),
  route: (algorithm, from, to) => api.call('GET', '/api/routes/run?algorithm=' + algorithm + '&from=' + encodeURIComponent(from) + (to ? '&to=' + encodeURIComponent(to) : '')),
  // runways, emergencies, analytics
  emergencies: () => api.call('GET', '/api/emergencies'),
  analytics: () => api.call('GET', '/api/analytics'),
  closeRunway: (n, reason, minutes) => api.call('POST', '/api/runways/' + n + '/close?reason=' + reason + (minutes ? '&minutes=' + minutes : '')),
  openRunway: (n) => api.call('POST', '/api/runways/' + n + '/open'),
  runwayMode: (n, value) => api.call('POST', '/api/runways/' + n + '/mode?value=' + value),
};
