// WAYON Ride History, Details, Cancellation & Receipt Download
(async function initRidesPage() {
  window.WayonAuth.initHeader('rides');
  const profile = await window.WayonAuth.requireAuth();
  if (!profile) return;

  const esc = window.WayonUI.escapeHtml;
  const fmt = window.WayonUI.formatCurrency;

  let currentFilter = 'ALL';
  let currentSort = 'desc';
  let currentQuery = '';
  let cachedRides = [];

  async function loadRides() {
    const listEl = document.getElementById('ridesList');
    listEl.innerHTML = `<div class="card" style="text-align:center;padding:32px;"><div class="spinner spinner-dark" style="margin:0 auto;"></div></div>`;
    try {
      const qs = new URLSearchParams({
        status: currentFilter,
        sort: currentSort,
        q: currentQuery
      });
      cachedRides = await window.WayonApi.request(`/bookings?${qs.toString()}`);
      renderRides();
    } catch (err) {
      window.WayonUI.showAlert('ridesAlert', err.message, 'error');
      listEl.innerHTML = '';
    }
  }

  function renderRides() {
    const listEl = document.getElementById('ridesList');
    if (!cachedRides || cachedRides.length === 0) {
      listEl.innerHTML = `
        <div class="card empty-state">
          <div class="icon-box"><i data-lucide="history"></i></div>
          <h3 style="font-size:18px;margin-bottom:6px;">No rides found</h3>
          <p style="margin-bottom:16px;">Try changing your filter or book a new cab across Bengaluru.</p>
          <a href="booking.html" class="btn btn-primary btn-sm">Book a Ride</a>
        </div>
      `;
      window.WayonUI.initIcons();
      return;
    }

    listEl.innerHTML = cachedRides.map(r => {
      const canCancel = r.rideStatus === 'DRIVER_ASSIGNED'
        || r.rideStatus === 'DRIVER_ARRIVING'
        || r.rideStatus === 'DRIVER_ARRIVED';
      const isActive = r.rideStatus !== 'RIDE_COMPLETED' && r.rideStatus !== 'RIDE_CANCELLED';

      return `
        <div class="ride-item">
          <div class="ride-item-head">
            <div style="display:flex;align-items:center;gap:10px;">
              <img src="${window.WayonUI.vehicleSvgPath(r.categoryCode)}" alt="${esc(r.categoryName)}" style="width:44px;height:28px;object-fit:contain;">
              <div>
                <strong>${esc(r.bookingCode)}</strong> · <span>${esc(r.categoryName)}</span>
                <div class="form-hint">${esc(window.WayonUI.formatDateTime(r.createdAt))}</div>
              </div>
            </div>
            <div style="display:flex;gap:6px;flex-wrap:wrap;">
              ${window.WayonUI.statusBadge(r.rideStatus)}
              ${window.WayonUI.statusBadge(r.paymentStatus)}
            </div>
          </div>

          <div class="ride-route">
            <div class="ride-point"><span class="dot-pickup"></span> ${esc(r.pickupName)}</div>
            <div class="ride-point"><span class="dot-drop"></span> ${esc(r.destinationName)}</div>
          </div>

          <div class="ride-meta-row">
            <div>
              <strong>${fmt(r.finalFare)}</strong>
              <span> · ${esc(r.paymentMethod)} · ${esc(r.distanceKm)} km</span>
            </div>
            <div style="display:flex;gap:8px;flex-wrap:wrap;">
              <button type="button" class="btn btn-secondary btn-sm view-ride-btn" data-id="${r.id}">Details</button>
              ${isActive ? `<a href="booking.html?bookingId=${r.id}" class="btn btn-soft btn-sm">Track</a>` : ''}
              <button type="button" class="btn btn-secondary btn-sm receipt-btn" data-id="${r.id}">Receipt</button>
              ${canCancel ? `<button type="button" class="btn btn-danger-outline btn-sm cancel-ride-btn" data-id="${r.id}">Cancel</button>` : ''}
            </div>
          </div>
        </div>
      `;
    }).join('');

    listEl.querySelectorAll('.view-ride-btn').forEach(btn => {
      btn.addEventListener('click', () => openDetailsModal(Number(btn.dataset.id)));
    });
    listEl.querySelectorAll('.receipt-btn').forEach(btn => {
      btn.addEventListener('click', () => downloadReceipt(Number(btn.dataset.id)));
    });
    listEl.querySelectorAll('.cancel-ride-btn').forEach(btn => {
      btn.addEventListener('click', () => openCancelModal(Number(btn.dataset.id)));
    });

    window.WayonUI.initIcons();
  }

  async function openDetailsModal(bookingId) {
    const modal = document.getElementById('rideModal');
    const body = document.getElementById('rideModalBody');
    modal.classList.remove('hidden');
    body.innerHTML = `<div class="spinner spinner-dark" style="margin:24px auto;"></div>`;
    try {
      const [b, payments] = await Promise.all([
        window.WayonApi.request(`/bookings/${bookingId}`),
        window.WayonApi.request(`/payments/booking/${bookingId}`)
      ]);
      body.innerHTML = `
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:14px;">
          <div>
            <h3 style="font-size:20px;">${esc(b.bookingCode)}</h3>
            <span class="form-hint">${esc(window.WayonUI.formatDateTime(b.createdAt))}</span>
          </div>
          <div>${window.WayonUI.statusBadge(b.rideStatus)}</div>
        </div>

        <div class="ride-route" style="margin-bottom:14px;">
          <div class="ride-point"><span class="dot-pickup"></span> ${esc(b.pickupName)}</div>
          <div class="ride-point"><span class="dot-drop"></span> ${esc(b.destinationName)}</div>
        </div>

        <div class="fare-breakdown-box" style="margin-bottom:14px;">
          <div class="fare-row"><span>Category</span><strong>${esc(b.categoryName)} (${esc(b.distanceKm)} km)</strong></div>
          <div class="fare-row"><span>Driver</span><strong>${esc(b.driver.fullName)} (${esc(b.driver.rating)} ★)</strong></div>
          <div class="fare-row"><span>Vehicle</span><strong>${esc(b.vehicle.model)} · ${esc(b.vehicle.registrationNumber)}</strong></div>
          <div class="fare-row"><span>Base + Distance + Time</span><span>${fmt(Number(b.baseFare) + Number(b.distanceFare) + Number(b.timeFare))}</span></div>
          <div class="fare-row"><span>Platform Fee &amp; Tax</span><span>${fmt(Number(b.platformFee) + Number(b.taxAmount))}</span></div>
          ${Number(b.discountAmount) > 0 ? `<div class="fare-row" style="color:var(--success);"><span>Discount (${esc(b.promoCode)})</span><span>-${fmt(b.discountAmount)}</span></div>` : ''}
          <div class="fare-row total"><span>Final Fare (${esc(b.paymentMethod)} · ${esc(b.paymentStatus)})</span><span>${fmt(b.finalFare)}</span></div>
        </div>

        <h4 style="font-size:14px;margin-bottom:8px;">Status History</h4>
        <div style="display:flex;flex-direction:column;gap:6px;margin-bottom:14px;">
          ${(b.statusHistory || []).map(h => `
            <div style="font-size:12.5px;border-left:2px solid var(--primary);padding-left:10px;">
              <strong>${esc(h.status.replaceAll('_', ' '))}</strong> · <span class="form-hint">${esc(window.WayonUI.formatDateTime(h.changedAt))}</span>
              <div>${esc(h.note || '')}</div>
            </div>
          `).join('')}
        </div>

        ${payments && payments.length > 0 ? `
          <h4 style="font-size:14px;margin-bottom:8px;">Payment Records</h4>
          <div style="display:flex;flex-direction:column;gap:6px;">
            ${payments.map(p => `
              <div style="font-size:12.5px;display:flex;justify-content:space-between;background:var(--bg);padding:8px 10px;border-radius:8px;">
                <span><strong>${esc(p.transactionId)}</strong> · ${esc(p.paymentMethod)}</span>
                ${window.WayonUI.statusBadge(p.status)}
              </div>
            `).join('')}
          </div>
        ` : ''}
      `;
    } catch (err) {
      body.innerHTML = `<div class="alert alert-error">${esc(err.message)}</div>`;
    }
  }

  function downloadReceipt(bookingId) {
    const r = cachedRides.find(x => x.id === bookingId);
    if (!r) return;
    const lines = [
      '==========================================',
      '        WAYON — RIDE RECEIPT (DEMO)       ',
      '        Move your way.                    ',
      '==========================================',
      `Booking ID     : ${r.bookingCode}`,
      `Date & Time    : ${window.WayonUI.formatDateTime(r.createdAt)}`,
      `Ride Status    : ${r.rideStatus}`,
      `Payment Method : ${r.paymentMethod}`,
      `Payment Status : ${r.paymentStatus}`,
      '------------------------------------------',
      `Pickup         : ${r.pickupName}`,
      `Destination    : ${r.destinationName}`,
      `Distance       : ${r.distanceKm} km (~${r.estimatedDurationMin} min)`,
      `Category       : ${r.categoryName}`,
      `Driver         : ${r.driver.fullName} (${r.driver.rating}*)`,
      `Vehicle        : ${r.vehicle.model} [${r.vehicle.registrationNumber}]`,
      '------------------------------------------',
      `Base Fare      : ${fmt(r.baseFare)}`,
      `Distance Fare  : ${fmt(r.distanceFare)}`,
      `Time Fare      : ${fmt(r.timeFare)}`,
      `Platform Fee   : ${fmt(r.platformFee)}`,
      `GST (5%)       : ${fmt(r.taxAmount)}`,
      `Promo Discount : -${fmt(r.discountAmount)}`,
      '------------------------------------------',
      `TOTAL FARE     : ${fmt(r.finalFare)}`,
      '==========================================',
      'Thank you for riding with WAYON.'
    ].join('\n');

    const blob = new Blob([lines], { type: 'text/plain;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `WAYON-Receipt-${r.bookingCode}.txt`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
    window.WayonUI.showToast(`Receipt downloaded for ${r.bookingCode}.`, 'success');
  }

  let cancelTargetId = null;
  function openCancelModal(bookingId) {
    cancelTargetId = bookingId;
    document.getElementById('cancelReasonInput').value = '';
    document.getElementById('cancelModal').classList.remove('hidden');
  }

  document.getElementById('confirmCancelBtn')?.addEventListener('click', async () => {
    if (!cancelTargetId) return;
    const btn = document.getElementById('confirmCancelBtn');
    const reason = document.getElementById('cancelReasonInput').value.trim();
    btn.disabled = true;
    try {
      await window.WayonApi.request(`/bookings/${cancelTargetId}/cancel`, {
        method: 'POST',
        body: { reason: reason || 'Cancelled by passenger' }
      });
      document.getElementById('cancelModal').classList.add('hidden');
      window.WayonUI.showToast('Ride cancelled. Any eligible wallet payment has been refunded.', 'success');
      await loadRides();
    } catch (err) {
      window.WayonUI.showToast(err.message, 'error');
    } finally {
      btn.disabled = false;
    }
  });

  document.getElementById('closeRideModalBtn')?.addEventListener('click', () => {
    document.getElementById('rideModal').classList.add('hidden');
  });
  document.getElementById('closeCancelModalBtn')?.addEventListener('click', () => {
    document.getElementById('cancelModal').classList.add('hidden');
  });

  document.querySelectorAll('.filter-tab').forEach(tab => {
    tab.addEventListener('click', () => {
      currentFilter = tab.dataset.status;
      document.querySelectorAll('.filter-tab').forEach(t => t.classList.toggle('active', t === tab));
      loadRides();
    });
  });

  document.getElementById('rideSearchInput')?.addEventListener('input', (e) => {
    currentQuery = e.target.value;
    loadRides();
  });

  document.getElementById('rideSortSelect')?.addEventListener('change', (e) => {
    currentSort = e.target.value;
    loadRides();
  });

  await loadRides();
})();
