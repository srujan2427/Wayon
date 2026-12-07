// WAYON Wallet, Simulated Top-Up, Transactions & Promo Offers
(async function initWalletPage() {
  window.WayonAuth.initHeader('wallet');
  const profile = await window.WayonAuth.requireAuth();
  if (!profile) return;

  const esc = window.WayonUI.escapeHtml;
  const fmt = window.WayonUI.formatCurrency;

  async function loadWallet() {
    try {
      const [wallet, promos] = await Promise.all([
        window.WayonApi.request('/wallet'),
        window.WayonApi.request('/promos/public', { auth: false })
      ]);

      document.getElementById('walletBalanceVal').textContent = fmt(wallet.balance);
      document.getElementById('rewardPointsVal').textContent = `${wallet.rewardPoints} pts`;

      const txList = document.getElementById('walletTxList');
      if (!wallet.transactions || wallet.transactions.length === 0) {
        txList.innerHTML = `<div class="empty-state"><p>No wallet transactions yet. Add simulated funds to get started.</p></div>`;
      } else {
        txList.innerHTML = wallet.transactions.map(tx => {
          const isPlus = tx.txType === 'CREDIT' || tx.txType === 'REFUND' || tx.txType === 'REWARD';
          return `
            <div class="tx-row">
              <div>
                <div style="font-weight:600;font-size:14px;">${esc(tx.description)}</div>
                <div class="form-hint">${esc(tx.transactionId)} · ${esc(window.WayonUI.formatDateTime(tx.createdAt))}</div>
              </div>
              <div style="text-align:right;">
                <div style="font-weight:700;color:${isPlus ? 'var(--success)' : 'var(--error)'};">
                  ${isPlus ? '+' : '-'}${fmt(tx.amount)}
                </div>
                <div class="form-hint">Bal: ${fmt(tx.balanceAfter)}</div>
              </div>
            </div>
          `;
        }).join('');
      }

      const promosList = document.getElementById('walletPromosList');
      promosList.innerHTML = (promos || []).map(p => `
        <div class="promo-pill-card">
          <div>
            <strong>${esc(p.code)}</strong>
            <div class="form-hint" style="color:var(--text);">${esc(p.description)}</div>
            <div class="form-hint">Min ride: ${fmt(p.minBookingAmount)}</div>
          </div>
          <a href="booking.html" class="btn btn-primary btn-sm">Use Now</a>
        </div>
      `).join('');
    } catch (err) {
      window.WayonUI.showAlert('walletAlert', err.message, 'error');
    }
  }

  document.querySelectorAll('.quick-topup-chip').forEach(btn => {
    btn.addEventListener('click', () => {
      document.getElementById('topupAmountInput').value = btn.dataset.amount;
    });
  });

  document.getElementById('topupForm')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    window.WayonUI.showAlert('walletAlert', '');
    const amount = Number(document.getElementById('topupAmountInput').value);
    const btn = document.getElementById('topupBtn');

    if (!amount || amount < 50 || amount > 25000) {
      window.WayonUI.showAlert('walletAlert', 'Please enter a simulated amount between Rs 50 and Rs 25,000.', 'error');
      return;
    }

    btn.disabled = true;
    btn.textContent = 'Adding demo money...';
    try {
      await window.WayonApi.request('/wallet/topup', {
        method: 'POST',
        body: {
          amount,
          idempotencyKey: window.WayonUI.newIdempotencyKey('topup')
        }
      });
      window.WayonUI.showToast(`Simulated Rs ${amount.toFixed(2)} added to WAYON Wallet.`, 'success');
      document.getElementById('topupAmountInput').value = '';
      await loadWallet();
    } catch (err) {
      window.WayonUI.showAlert('walletAlert', err.message, 'error');
    } finally {
      btn.disabled = false;
      btn.textContent = 'Add Demo Money';
    }
  });

  await loadWallet();
})();
