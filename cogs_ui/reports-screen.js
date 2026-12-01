// reports-screen.js
// Adds the Genre, Ownership and Purchase report screens to index.html.
// Load AFTER the main script:  <script src="reports-screen.js"></script>
// Reuses the page's own api(), esc(), peso() and showScreen().

(function () {
  // ---------- styles (same palette as the main page) ----------
  const style = document.createElement('style');
  style.textContent = `
    .rp-filters { display:flex; gap:12px; flex-wrap:wrap; align-items:flex-end; margin-bottom:12px; }
    .rp-filters .field { flex:1 1 150px; }
    .rp-filters label { display:block; font-size:16px; margin-bottom:4px; }
    .rp-filters select { width:100%; border-radius:14px; padding:12px 16px; }
    .rp-genre td { background:rgba(138,43,226,.35); font-family:'Silkscreen',sans-serif; color:var(--pink); }
    .rp-total td { border-top:2px solid var(--pink); font-weight:700; color:var(--pink); }
    .rp-num { text-align:right; }
    .rp-panel { max-width:1100px; }
  `;
  document.head.appendChild(style);

  // ---------- screens ----------
  const dates = (id, s, e) => `
    <div class="field"><label for="${id}Start">From</label><input type="date" id="${id}Start" value="${s}"></div>
    <div class="field"><label for="${id}End">To</label><input type="date" id="${id}End" value="${e}"></div>`;
  const today = new Date().toISOString().slice(0, 10);

  const wrap = (id, title, filters, body) => `
    <section id="${id}" class="screen">
      <div class="page-head"><h2>${title}</h2><hr></div>
      <div class="panel rp-panel">
        <div class="rp-filters">${filters}<button class="btn small" id="${id}Run">Run report</button></div>
        <div class="msg" id="${id}Msg" role="status"></div>
        <div id="${id}Out"></div>
      </div>
      <button class="btn back" data-rp-back>Back to menu</button>
    </section>`;

  const html =
    wrap('rpLib', 'Game library',
      dates('rpLib', '2000-01-01', today) +
      `<div class="field"><label for="rpLibGenre">Genre</label>
         <select id="rpLibGenre"><option value="">All genres</option></select></div>
       <div class="field"><label for="rpLibStatus">Status</label>
         <select id="rpLibStatus"><option value="">Any status</option><option>Available</option><option>Unavailable</option></select></div>
       <div class="field"><label for="rpLibDev">Developer</label>
         <select id="rpLibDev"><option value="">All developers</option></select></div>`) +
    wrap('rpGenre', 'Games by genre',
      dates('rpGenre', '2000-01-01', today) +
      `<div class="field"><label for="rpGenreSel">Genre</label>
         <select id="rpGenreSel"><option value="">All genres</option></select></div>`) +
    wrap('rpOwn', 'Game ownership',
      `<div class="field"><label for="rpOwnUser">Steam ID (optional)</label>
         <input id="rpOwnUser" inputmode="numeric" autocomplete="off"></div>` +
      dates('rpOwn', '2000-01-01', today)) +
    wrap('rpBuy', 'Purchases per game',
      dates('rpBuy', '2000-01-01', today) +
      `<div class="field"><label for="rpBuySort">Sort by</label>
         <select id="rpBuySort"><option value="amount">Total paid</option><option value="purchases">Purchases</option></select></div>`);
  document.body.insertAdjacentHTML('beforeend', html);

  // ---------- menu buttons ----------
  const signOut = document.getElementById('signOutBtn');
  [['rpLib', 'Game library'], ['rpGenre', 'Games by genre'], ['rpOwn', 'Game ownership'], ['rpBuy', 'Purchase report']].forEach(([id, label]) => {
    const b = document.createElement('button');
    b.className = 'btn'; b.textContent = label;
    b.addEventListener('click', () => showScreen(id));
    signOut.before(b);
  });
  document.querySelectorAll('[data-rp-back]').forEach(b => b.addEventListener('click', () => showScreen('menu')));

  // ---------- helpers ----------
  const val = id => document.getElementById(id).value.trim();
  const msg = (id, text, isErr) => {
    const m = document.getElementById(id + 'Msg');
    m.textContent = text; m.className = 'msg' + (isErr ? ' error' : '');
  };
  const qs = o => Object.entries(o).filter(([, v]) => v).map(([k, v]) => k + '=' + encodeURIComponent(v)).join('&');

  // ---------- Game Library report ----------
  async function runLib() {
    try {
      msg('rpLib', '');
      const rows = await api('/api/reports/library?' + qs({
        start: val('rpLibStart'), end: val('rpLibEnd'), genre: val('rpLibGenre'),
        status: val('rpLibStatus'), developer_id: val('rpLibDev') }));
      document.getElementById('rpLibOut').innerHTML = buildTable(rows, [
        ['ID', r => r.game_id],
        ['Game', r => esc(r.game_name)],
        ['Genre', r => esc(r.genre)],
        ['Status', r => r.status],
        ['Release date', r => r.release_date],
        ['Developer', r => esc(r.developer_name)],
      ]);
    } catch (e) { msg('rpLib', e.message, true); }
  }

  // ---------- Genre report ----------
  async function runGenre() {
    try {
      msg('rpGenre', '');
      const rows = await api('/api/reports/genre?' + qs({ start: val('rpGenreStart'), end: val('rpGenreEnd'), genre: val('rpGenreSel') }));
      const out = document.getElementById('rpGenreOut');
      if (!rows.length) { out.innerHTML = '<div class="empty">No games match these filters.</div>'; return; }
      let body = '', last = null;
      rows.forEach(r => {
        if (r.genre !== last) {
          const n = rows.filter(x => x.genre === r.genre).length;
          body += `<tr class="rp-genre"><td colspan="3">${esc(r.genre)} (${n})</td></tr>`;
          last = r.genre;
        }
        body += `<tr><td>${esc(r.game_name)}</td><td>${esc(r.developer_name)}</td><td>${r.release_date}</td></tr>`;
      });
      out.innerHTML = `<table><thead><tr><th>Game</th><th>Developer</th><th>Release date</th></tr></thead><tbody>${body}</tbody></table>`;
    } catch (e) { msg('rpGenre', e.message, true); }
  }

  // ---------- Ownership report ----------
  async function runOwn() {
    try {
      msg('rpOwn', '');
      const rows = await api('/api/reports/ownership?' + qs({ steam_id: val('rpOwnUser'), start: val('rpOwnStart'), end: val('rpOwnEnd') }));
      document.getElementById('rpOwnOut').innerHTML = buildTable(rows, [
        ['Steam ID', r => r.steam_id],
        ['Username', r => esc(r.username)],
        ['Owned games', r => esc(r.owned_games)],
        ['Count', r => r.game_count],
      ]);
    } catch (e) { msg('rpOwn', e.message, true); }
  }

  // ---------- Purchase report ----------
  async function runBuy() {
    try {
      msg('rpBuy', '');
      const d = await api('/api/reports/purchases?' + qs({ start: val('rpBuyStart'), end: val('rpBuyEnd'), sort: val('rpBuySort') }));
      const out = document.getElementById('rpBuyOut');
      if (!d.rows.length) { out.innerHTML = '<div class="empty">No completed purchases in this period.</div>'; return; }
      const body = d.rows.map(r => `<tr><td>${r.game_id}</td><td>${esc(r.game_name)}</td><td>${esc(r.developer_name)}</td>
        <td>${esc(r.genre)}</td><td class="rp-num">${r.purchases}</td><td class="rp-num">${peso(r.total_paid)}</td></tr>`).join('');
      out.innerHTML = `<table><thead><tr><th>ID</th><th>Game</th><th>Developer</th><th>Genre</th>
        <th class="rp-num">Purchases</th><th class="rp-num">Total paid</th></tr></thead>
        <tbody>${body}</tbody>
        <tfoot><tr class="rp-total"><td colspan="4">Grand total</td>
        <td class="rp-num">${d.grand_total_purchases}</td><td class="rp-num">${peso(d.overall_revenue)}</td></tr></tfoot></table>`;
    } catch (e) { msg('rpBuy', e.message, true); }
  }

  document.getElementById('rpLibRun').addEventListener('click', runLib);
  document.getElementById('rpGenreRun').addEventListener('click', runGenre);
  document.getElementById('rpOwnRun').addEventListener('click', runOwn);
  document.getElementById('rpBuyRun').addEventListener('click', runBuy);
  document.getElementById('rpBuySort').addEventListener('change', runBuy);

  // ---------- load data when a report screen opens ----------
  const baseShow = showScreen;
  showScreen = function (id) {
    baseShow(id);
    if (id === 'rpLib') Promise.all([loadGenres(), loadDevs()]).then(runLib);
    if (id === 'rpGenre') loadGenres().then(runGenre);
    if (id === 'rpOwn') runOwn();
    if (id === 'rpBuy') runBuy();
  };

  async function loadGenres() {
    const sels = [document.getElementById('rpGenreSel'), document.getElementById('rpLibGenre')];
    if (sels[0].options.length > 1) return;
    try {
      const genres = await api('/api/reports/genres');
      sels.forEach(sel => genres.forEach(g => sel.add(new Option(g, g))));
    } catch (e) { msg('rpGenre', e.message, true); }
  }

  async function loadDevs() {
    const sel = document.getElementById('rpLibDev');
    if (sel.options.length > 1) return;
    try {
      (await api('/api/reports/developers')).forEach(d => sel.add(new Option(d.developer_name, d.developer_id)));
    } catch (e) { msg('rpLib', e.message, true); }
  }
})();
