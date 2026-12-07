// WAYON Passenger Dashboard
(async function initDashboard() {
  window.WayonAuth.initHeader('dashboard');
  const profile = await window.WayonAuth.requireAuth();
  if (!profile) return;

  const esc = window.WayonUI.escapeHtml;
  const dateEl = document.getElementById('currentDateLabel');
  if (dateEl) {
    dateEl.textContent = new Date().toLocaleDateString('en-IN', {
      weekday: 'long', day: 'numeric', month: 'long', year: 'numeric'
    });
  }

  // Load locations for Quick Book Ride
  let locations = [];
  try {
    locations = await window.WayonApi.request('/locations', { auth: false });
    const pickupSel = document.getElementById('quickPickup');
    const destSel = document.getElementById('quickDestination');
    if (pickupSel && destSel) {
      const optionsHtml = locations.map(l =>
        `<option value="${esc(l.name)}">${esc(l.name)} (${esc(l.area)})</option>`
      ).join('');
      pickupSel.innerHTML = `<option value="">Select pickup location</option>` + optionsHtml;
      destSel.innerHTML = `<option value="">Select destination</option>` + optionsHtml;
      if (locations.length >= 2) {
        pickupSel.value = locations[0].name;
        destSel.value = locations[1].name;
      }
    }
  } catch {
    // Fallback handled gracefully
  }

  document.getElementById('quickBookForm')?.addEventListener('submit', (e) => {
    e.preventDefault();
    const pickup = document.getElementById('quickPickup').value;
    const dest = document.getElementById('quickDestination').value;
    if (!pickup || !dest) {
      window.WayonUI.showToast('Please select both pickup and destination.', 'error');
      return;
    }
    if (pickup === dest) {
      window.WayonUI.showToast('Pickup and destination cannot be the same.', 'error');
      return;
    }
    window.location.href = `booking.html?pickup=${encodeURIComponent(pickup)}&destination=${encodeURIComponent(dest)}`;
  });

  try {
    const data = await window.WayonApi.request('/dashboard');
    document.getElementById('userNameHeading').textContent = data.user.fullName;
    document.getElementById('statWallet').textContent = window.WayonUI.formatCurrency(data.walletBalance);
    document.getElementById('statPoints').textContent = `${data.rewardPoints} pts`;
    document.getElementById('statTotalRides').textContent = data.totalRides;
    document.getElementById('statActiveRides').textContent = data.activeRides;

    const ridesEl = document.getElementById('recentRidesList');
    if (!data.recentRides || data.recentRides.length === 0) {
      ridesEl.innerHTML = `
        <div class="empty-state">
          <div class="icon-box"><i data-lucide="car"></i></div>
          <p>No rides booked yet. Use Quick Book to start your first WAYON ride.</p>
        </div>
      `;
    } else {
      ridesEl.innerHTML = data.recentRides.map(r => `
        <div class="ride-item">
          <div class="ride-item-head">
            <div>
              <strong>${esc(r.bookingCode)}</strong>
              <span class="form-hint"> · ${esc(r.categoryName)}</span>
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
            <span>${esc(window.WayonUI.formatDateTime(r.createdAt))}</span>
            <div style="display:flex;align-items:center;gap:10px;">
              <strong>${window.WayonUI.formatCurrency(r.finalFare)}</strong>
              ${(r.rideStatus !== 'RIDE_COMPLETED' && r.rideStatus !== 'RIDE_CANCELLED')
                ? `<a href="booking.html?bookingId=${r.id}" class="btn btn-soft btn-sm">Track</a>`
                : `<a href="rides.html" class="btn btn-secondary btn-sm">Details</a>`}
            </div>
          </div>
        </div>
      `).join('');
    }

    const promosEl = document.getElementById('dashboardPromosList');
    if (data.promos && data.promos.length > 0) {
      promosEl.innerHTML = data.promos.map(p => `
        <div class="promo-pill-card">
          <div>
            <strong>${esc(p.code)}</strong>
            <div class="form-hint" style="color:var(--text);margin-top:2px;">${esc(p.description)}</div>
          </div>
          <button type="button" class="btn btn-secondary btn-sm copy-promo-btn" data-code="${esc(p.code)}">Copy</button>
        </div>
      `).join('');
      promosEl.querySelectorAll('.copy-promo-btn').forEach(btn => {
        btn.addEventListener('click', async () => {
          try {
            await navigator.clipboard.writeText(btn.dataset.code);
            window.WayonUI.showToast(`Promo code ${btn.dataset.code} copied.`, 'success');
          } catch {
            window.WayonUI.showToast(`Use code: ${btn.dataset.code}`, 'info');
          }
        });
      });
    } else {
      promosEl.innerHTML = `<p class="form-hint">No active promotions right now.</p>`;
    }

    window.WayonUI.initIcons();
  } catch (err) {
    window.WayonUI.showAlert('dashboardAlert', err.message, 'error');
  }
})();
