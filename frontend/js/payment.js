// WAYON Demo Payment Processor UI
window.WayonPayment = {
  async executePayment({ bookingId, paymentMethod, simulateFailure = false, idempotencyKey }) {
    return window.WayonApi.request('/payments', {
      method: 'POST',
      body: {
        bookingId,
        paymentMethod,
        simulateFailure,
        idempotencyKey: idempotencyKey || window.WayonUI.newIdempotencyKey('pay')
      }
    });
  },

  renderPaymentBox(container, booking, onUpdated) {
    if (!container || !booking) return;
    const esc = window.WayonUI.escapeHtml;
    const fmt = window.WayonUI.formatCurrency;

    if (booking.rideStatus === 'RIDE_CANCELLED') {
      container.innerHTML = `
        <div class="alert alert-neutral">
          Ride cancelled. Payment Status: <strong>${esc(booking.paymentStatus)}</strong>
        </div>
      `;
      return;
    }

    if (booking.paymentStatus === 'PAID') {
      container.innerHTML = `
        <div class="alert alert-success" style="margin-bottom:0;">
          <i data-lucide="check-circle-2"></i>
          <div>
            <strong>Payment Completed (${esc(booking.paymentMethod)})</strong><br>
            <span>Amount Paid: ${fmt(booking.finalFare)}</span>
          </div>
        </div>
      `;
      window.WayonUI.initIcons();
      return;
    }

    let selectedMethod = booking.paymentMethod || 'UPI';
    container.innerHTML = `
      <div class="card card-compact" style="background:var(--bg);">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:10px;">
          <strong>Complete Demo Payment</strong>
          <strong>${fmt(booking.finalFare)}</strong>
        </div>
        <p class="form-hint" style="margin-bottom:12px;">
          Simulated payment gateway for demonstration. No real UPI PIN, card details, or real money transfer occurs.
        </p>
        <div class="payment-methods-grid" style="margin-bottom:12px;">
          <button type="button" class="pay-method-btn ${selectedMethod === 'UPI' ? 'selected' : ''}" data-pay="UPI">
            <i data-lucide="smartphone"></i><span>Demo UPI</span>
          </button>
          <button type="button" class="pay-method-btn ${selectedMethod === 'WALLET' ? 'selected' : ''}" data-pay="WALLET">
            <i data-lucide="wallet"></i><span>WAYON Wallet</span>
          </button>
          <button type="button" class="pay-method-btn ${selectedMethod === 'CASH' ? 'selected' : ''}" data-pay="CASH">
            <i data-lucide="banknote"></i><span>Cash</span>
          </button>
        </div>
        <div id="paymentInlineAlert" class="alert hidden"></div>
        <div style="display:flex;gap:10px;flex-wrap:wrap;">
          <button type="button" id="payNowBtn" class="btn btn-primary btn-sm">Pay ${fmt(booking.finalFare)} (Demo)</button>
          <button type="button" id="simulateFailBtn" class="btn btn-secondary btn-sm">Simulate Failed Tx</button>
        </div>
      </div>
    `;
    window.WayonUI.initIcons();

    container.querySelectorAll('[data-pay]').forEach(btn => {
      btn.addEventListener('click', () => {
        selectedMethod = btn.dataset.pay;
        container.querySelectorAll('[data-pay]').forEach(b => b.classList.toggle('selected', b === btn));
      });
    });

    const runPay = async (simulateFailure) => {
      const payBtn = container.querySelector('#payNowBtn');
      const failBtn = container.querySelector('#simulateFailBtn');
      payBtn.disabled = true;
      failBtn.disabled = true;
      window.WayonUI.showAlert('paymentInlineAlert', '');

      try {
        const res = await this.executePayment({
          bookingId: booking.id,
          paymentMethod: selectedMethod,
          simulateFailure,
          idempotencyKey: window.WayonUI.newIdempotencyKey('pay')
        });
        if (res.status === 'FAILED') {
          window.WayonUI.showAlert(
            'paymentInlineAlert',
            `Demo payment failed (Tx ID: ${res.transactionId}): ${res.failureReason || 'Simulated failure'}. You can retry below.`,
            'error'
          );
          if (onUpdated) await onUpdated();
        } else {
          window.WayonUI.showToast(`Payment recorded (${res.transactionId})`, 'success');
          if (onUpdated) await onUpdated();
        }
      } catch (err) {
        window.WayonUI.showAlert('paymentInlineAlert', err.message, 'error');
      } finally {
        if (document.body.contains(payBtn)) {
          payBtn.disabled = false;
          failBtn.disabled = false;
        }
      }
    };

    container.querySelector('#payNowBtn')?.addEventListener('click', () => runPay(false));
    container.querySelector('#simulateFailBtn')?.addEventListener('click', () => runPay(true));
  }
};
