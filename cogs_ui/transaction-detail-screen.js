// Transaction Detail screen. Load with <script src="transaction-detail-screen.js"></script>
// after the main script. It adds its own "Transaction details" menu button.
(function () {
  document.body.insertAdjacentHTML('beforeend', `
  <section id="txndetail" class="screen">
    <div class="page-head"><h2>Transaction details</h2><hr></div>
    <div class="panel">
      <div class="user-form">
        <div class="field"><label for="dTxn">Transaction ID</label><input id="dTxn" inputmode="numeric" autocomplete="off"></div>
        <div class="field"><label for="dGame">Game</label><select id="dGame"></select></div>
        <div class="field"><label for="dPrice">Price</label><input id="dPrice" inputmode="decimal" autocomplete="off"></div>
        <button class="btn small" id="dSave">Add game</button>
        <button class="btn small" id="dCancel" hidden>Cancel</button>
      </div>
      <div class="user-form">
        <div class="field"><label for="fdTxn">Filter: transaction ID</label><input id="fdTxn" inputmode="numeric" autocomplete="off"></div>
        <div class="field"><label for="fdGame">Game</label><select id="fdGame"></select></div>
        <div class="field"><label for="fdSort">Sort by</label><select id="fdSort"><option value="game">Transaction / game</option><option value="price">Highest price</option></select></div>
      </div>
      <div class="msg" id="dMsg" role="status"></div>
      <div id="dTable"></div>
    </div>
    <button class="btn back" id="dBack">Back to menu</button>
  </section>`);

  const $ = id => document.getElementById(id);
  let editing = null;
  const msg = (t, err) => { $('dMsg').textContent = t; $('dMsg').className = 'msg' + (err ? ' error' : ''); };

  async function loadGames() {
    const keep = $('fdGame').value;
    const games = await api('/api/transaction-details/games/list');
    const opts = games.map(g => `<option value="${g.game_id}">${esc(g.game_name)}</option>`).join('');
    $('dGame').innerHTML = opts;
    $('fdGame').innerHTML = '<option value="">All games</option>' + opts;
    $('fdGame').value = keep;
  }

  async function renderDetails() {
    try {
      await loadGames();
      const p = new URLSearchParams();
      [['transaction_id','fdTxn'],['game_id','fdGame'],['sort','fdSort']]
        .forEach(([k, id]) => { const v = $(id).value.trim(); if (v) p.set(k, v); });
      const rows = await api('/api/transaction-details?' + p);
      let html = buildTable(rows, [
        ['Transaction', r => r.transaction_id],
        ['Game ID', r => r.game_id],
        ['Game', r => esc(r.game_name)],
        ['Price', r => peso(Number(r.game_price))],
        ['Txn status', r => r.transaction_status],
        ['', r => `<div class="actions">
          <button class="btn small" data-act="edit" data-t="${r.transaction_id}" data-g="${r.game_id}" data-price="${r.game_price}">Edit price</button>
          <button class="btn small danger" data-act="del" data-t="${r.transaction_id}" data-g="${r.game_id}">Remove</button></div>`],
      ]);
      if ($('fdTxn').value.trim() && rows.length) {
        const total = rows.reduce((s, r) => s + Number(r.game_price), 0);
        html += `<div class="profile">Transaction ${esc($('fdTxn').value.trim())} total: <strong>${peso(total)}</strong></div>`;
      }
      $('dTable').innerHTML = html;
    } catch (e) { msg(e.message, true); }
  }

  function resetForm() {
    editing = null;
    $('dTxn').value = ''; $('dTxn').disabled = false;
    $('dGame').disabled = false; $('dPrice').value = '';
    $('dSave').textContent = 'Add game'; $('dCancel').hidden = true;
  }

  $('dSave').addEventListener('click', async () => {
    try {
      if (editing) {
        await api(`/api/transaction-details/${editing.t}/${editing.g}`, { method: 'PUT',
          body: JSON.stringify({ game_price: $('dPrice').value }) });
        msg('Price updated.');
      } else {
        await api('/api/transaction-details', { method: 'POST', body: JSON.stringify({
          transaction_id: $('dTxn').value, game_id: $('dGame').value, game_price: $('dPrice').value }) });
        msg('Game added to transaction.');
      }
      resetForm(); renderDetails();
    } catch (e) { msg(e.message, true); }
  });
  $('dCancel').addEventListener('click', () => { resetForm(); msg(''); });

  ['fdTxn', 'fdGame', 'fdSort'].forEach(id =>
    $(id).addEventListener(id === 'fdTxn' ? 'input' : 'change', renderDetails));

  $('dTable').addEventListener('click', async e => {
    const b = e.target.closest('button[data-act]');
    if (!b) return;
    const { t, g, price } = b.dataset;
    try {
      if (b.dataset.act === 'edit') {
        editing = { t, g };
        $('dTxn').value = t; $('dTxn').disabled = true;
        $('dGame').value = g; $('dGame').disabled = true;
        $('dPrice').value = price;
        $('dSave').textContent = 'Save price'; $('dCancel').hidden = false;
        msg('Only the price can be changed.');
      } else {
        if (!confirm('Remove this game from transaction ' + t + '?')) return;
        await api(`/api/transaction-details/${t}/${g}`, { method: 'DELETE' });
        msg('Row removed.'); renderDetails();
      }
    } catch (err) { msg(err.message, true); }
  });

  // Add a menu button right after the Transactions button.
  const after = document.querySelector('.menu [data-go="txnrec"], .menu [data-go="transactions"]');
  const btn = document.createElement('button');
  btn.className = 'btn'; btn.dataset.go = 'txndetail'; btn.textContent = 'Transaction details';
  if (after) after.insertAdjacentElement('afterend', btn); else document.querySelector('.menu').prepend(btn);
  btn.addEventListener('click', () => { showScreen('txndetail'); resetForm(); msg(''); renderDetails(); });
  $('dBack').addEventListener('click', () => showScreen('menu'));
})();
