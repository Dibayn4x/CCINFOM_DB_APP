// Transaction Record (header) screen. Load with <script src="transactions-screen.js"></script>
// after the main script. It takes over the existing "Transactions" menu button.
(function () {
  document.body.insertAdjacentHTML('beforeend', `
  <section id="txnrec" class="screen">
    <div class="page-head"><h2>Transactions</h2><hr></div>
    <div class="panel">
      <div class="user-form">
        <div class="field"><label for="tSteam">Steam ID</label><input id="tSteam" inputmode="numeric" autocomplete="off"></div>
        <div class="field"><label for="tDate">Purchase date</label><input id="tDate" type="date"></div>
        <div class="field"><label for="tPay">Payment method</label><select id="tPay"><option>Credit Card</option><option>GCash</option><option>PayPal</option></select></div>
        <div class="field"><label for="tStatus">Status</label><select id="tStatus"><option>Pending</option><option>Completed</option><option>Cancelled</option></select></div>
        <button class="btn small" id="tSave">Add transaction</button>
        <button class="btn small" id="tCancel" hidden>Cancel</button>
      </div>
      <div class="user-form">
        <div class="field"><label for="ftSteam">Filter: Steam ID</label><input id="ftSteam" inputmode="numeric" autocomplete="off"></div>
        <div class="field"><label for="ftStatus">Status</label><select id="ftStatus"><option value="">All</option><option>Pending</option><option>Completed</option><option>Cancelled</option></select></div>
        <div class="field"><label for="ftFrom">From</label><input id="ftFrom" type="date"></div>
        <div class="field"><label for="ftTo">To</label><input id="ftTo" type="date"></div>
        <div class="field"><label for="ftSort">Sort by</label><select id="ftSort"><option value="date">Purchase date</option><option value="id">Transaction ID</option></select></div>
      </div>
      <div class="msg" id="tMsg" role="status"></div>
      <div id="tProfile"></div>
      <div id="tTable"></div>
    </div>
    <button class="btn back" id="tBack">Back to menu</button>
  </section>`);

  const $ = id => document.getElementById(id);
  let editing = null;
  const msg = (t, err) => { $('tMsg').textContent = t; $('tMsg').className = 'msg' + (err ? ' error' : ''); };
  const today = () => new Date().toISOString().slice(0, 10);

  async function renderTxns() {
    try {
      const p = new URLSearchParams();
      [['steam_id','ftSteam'],['status','ftStatus'],['from','ftFrom'],['to','ftTo'],['sort','ftSort']]
        .forEach(([k, id]) => { const v = $(id).value.trim(); if (v) p.set(k, v); });
      const rows = await api('/api/transactions?' + p);
      $('tTable').innerHTML = buildTable(rows, [
        ['ID', t => t.transaction_id],
        ['Steam ID', t => t.steam_id],
        ['User', t => esc(t.username)],
        ['Date', t => t.purchase_date],
        ['Payment', t => t.payment_method],
        ['Status', t => t.transaction_status],
        ['', t => `<div class="actions">
          <button class="btn small" data-act="view" data-id="${t.transaction_id}">View</button>
          <button class="btn small" data-act="edit" data-id="${t.transaction_id}">Edit</button>
          <button class="btn small danger" data-act="del" data-id="${t.transaction_id}">Delete</button></div>`],
      ]);
    } catch (e) { msg(e.message, true); }
  }

  function resetForm() {
    editing = null;
    $('tSteam').value = ''; $('tSteam').disabled = false;
    $('tDate').value = today(); $('tDate').disabled = false;
    $('tPay').value = 'Credit Card'; $('tStatus').value = 'Pending';
    $('tSave').textContent = 'Add transaction'; $('tCancel').hidden = true;
  }

  $('tSave').addEventListener('click', async () => {
    const body = JSON.stringify({ steam_id: $('tSteam').value, purchase_date: $('tDate').value,
      payment_method: $('tPay').value, transaction_status: $('tStatus').value });
    try {
      if (editing) { await api('/api/transactions/' + editing, { method: 'PUT', body }); msg('Transaction updated.'); }
      else { await api('/api/transactions', { method: 'POST', body }); msg('Transaction added.'); }
      resetForm(); renderTxns();
    } catch (e) { msg(e.message, true); }
  });
  $('tCancel').addEventListener('click', () => { resetForm(); msg(''); });

  ['ftSteam', 'ftStatus', 'ftFrom', 'ftTo', 'ftSort'].forEach(id =>
    $(id).addEventListener(id === 'ftSteam' ? 'input' : 'change', renderTxns));

  $('tTable').addEventListener('click', async e => {
    const b = e.target.closest('button[data-act]');
    if (!b) return;
    const id = b.dataset.id;
    try {
      if (b.dataset.act === 'del') {
        if (!confirm('Delete transaction ' + id + '?')) return;
        await api('/api/transactions/' + id, { method: 'DELETE' });
        msg('Transaction deleted.'); $('tProfile').innerHTML = ''; renderTxns();
        return;
      }
      const t = await api('/api/transactions/' + id);
      if (b.dataset.act === 'view') {
        $('tProfile').innerHTML = `<div class="profile"><strong>Transaction ${t.transaction_id}</strong><br>
          User: ${esc(t.username)} (${t.steam_id}) | Date: ${t.purchase_date}<br>
          Payment: ${t.payment_method} | Status: ${t.transaction_status}</div>`;
      } else {
        editing = id;
        $('tSteam').value = t.steam_id; $('tSteam').disabled = true;
        $('tDate').value = t.purchase_date; $('tDate').disabled = true;
        $('tPay').value = t.payment_method; $('tStatus').value = t.transaction_status;
        $('tSave').textContent = 'Save changes'; $('tCancel').hidden = false;
        msg('Only payment method and status can be changed.');
      }
    } catch (err) { msg(err.message, true); }
  });

  // Point the existing Transactions menu button at this screen (the main script reads data-go on click).
  const menuBtn = document.querySelector('.menu [data-go="transactions"]');
  if (menuBtn) {
    menuBtn.dataset.go = 'txnrec';
    menuBtn.addEventListener('click', () => { resetForm(); msg(''); renderTxns(); });
  }
  $('tBack').addEventListener('click', () => showScreen('menu'));
  resetForm();
})();
