// WAYON Booking Flow, Location Search, Leaflet Map + Fallback, Category Selection & Tracking
(async function initBookingPage() {
  window.WayonAuth.initHeader('booking');
  const profile = await window.WayonAuth.requireAuth();
  if (!profile) return;

  const esc = window.WayonUI.escapeHtml;
  let locations = [];
  let state = {
    pickup: null,       // { name, lat, lng }
    destination: null,  // { name, lat, lng }
    estimate: null,
    selectedCategory: 'MINI',
    paymentMethod: 'UPI',
    promoCode: '',
    activeBooking: null,
    submitting: false,
    idempotencyKey: window.WayonUI.newIdempotencyKey('book')
  };

  // Map controller with automatic Leaflet -> Fallback transition
  const mapCtrl = {
    map: null,
    pickupMarker: null,
    destMarker: null,
    routeLine: null,
    vehicleMarker: null,
    fallbackMode: false,

    init() {
      const container = document.getElementById('bookingMap');
      if (!container || typeof window.L === 'undefined') {
        this.enableFallback('Map library unavailable — using WAYON offline route preview.');
        return;
      }
      try {
        this.map = window.L.map(container, { zoomControl: true }).setView([12.9716, 77.5946], 12);
        const tiles = window.L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
          attribution: '&copy; OpenStreetMap contributors',
          maxZoom: 18
        });
        let tileErrors = 0;
        tiles.on('tileerror', () => {
          tileErrors++;
          if (tileErrors >= 4 && !this.fallbackMode) {
            this.enableFallback('OpenStreetMap tiles unavailable — manual Bengaluru route fallback active.');
          }
        });
        tiles.addTo(this.map);

        this.map.on('click', (e) => {
          if (state.activeBooking) return;
          const { lat, lng } = e.latlng;
          const label = `Pinned Spot (${lat.toFixed(4)}, ${lng.toFixed(4)})`;
          if (!state.pickup) {
            setPickup({ name: label, lat, lng });
          } else {
            setDestination({ name: label, lat, lng });
          }
        });
      } catch {
        this.enableFallback('Map service failed — using WAYON manual route fallback.');
      }
    },

    enableFallback(reason) {
      this.fallbackMode = true;
      const container = document.getElementById('bookingMap');
      const statusLabel = document.getElementById('mapStatusText');
      if (statusLabel) statusLabel.textContent = reason;
      if (container) {
        container.innerHTML = `
          <div class="map-fallback-view">
            <div class="icon-box"><i data-lucide="map-pin"></i></div>
            <h4 style="font-size:16px;">Interactive Route Preview (Fallback Mode)</h4>
            <p class="form-hint" style="max-width:340px;">${esc(reason)} All booking, fare calculation, and dispatch features work normally.</p>
            <div id="fallbackRouteSummary" class="card card-compact" style="width:100%;max-width:360px;text-align:left;">
              <div class="form-hint">Select pickup and destination to preview route distance.</div>
            </div>
          </div>
        `;
        window.WayonUI.initIcons();
      }
      this.updateRoute();
    },

    updateRoute() {
      if (this.fallbackMode) {
        const box = document.getElementById('fallbackRouteSummary');
        if (box) {
          if (state.pickup && state.destination) {
            box.innerHTML = `
              <div class="ride-route">
                <div class="ride-point"><span class="dot-pickup"></span> ${esc(state.pickup.name)}</div>
                <div class="ride-point"><span class="dot-drop"></span> ${esc(state.destination.name)}</div>
              </div>
              ${state.estimate ? `<div class="form-hint" style="margin-top:8px;">Distance: <strong>${esc(state.estimate.distanceKm)} km</strong> · Est. ${esc(state.estimate.estimatedDurationMin)} min</div>` : ''}
            `;
          }
        }
        return;
      }

      if (!this.map) return;
      if (this.pickupMarker) this.map.removeLayer(this.pickupMarker);
      if (this.destMarker) this.map.removeLayer(this.destMarker);
      if (this.routeLine) this.map.removeLayer(this.routeLine);

      const pts = [];
      if (state.pickup) {
        this.pickupMarker = window.L.marker([state.pickup.lat, state.pickup.lng])
          .addTo(this.map).bindPopup(`Pickup: ${esc(state.pickup.name)}`);
        pts.push([state.pickup.lat, state.pickup.lng]);
      }
      if (state.destination) {
        this.destMarker = window.L.marker([state.destination.lat, state.destination.lng])
          .addTo(this.map).bindPopup(`Destination: ${esc(state.destination.name)}`);
        pts.push([state.destination.lat, state.destination.lng]);
      }
      if (pts.length === 2) {
        this.routeLine = window.L.polyline(pts, { color: '#F07832', weight: 5, dashArray: '8, 8' }).addTo(this.map);
        this.map.fitBounds(window.L.latLngBounds(pts), { padding: [50, 50] });
      } else if (pts.length === 1) {
        this.map.setView(pts[0], 13);
      }
    },

    showSimulatedVehicle(pLat, pLng, dLat, dLng, progress, rideStatus) {
      if (this.fallbackMode || !this.map) {
        const statusLabel = document.getElementById('mapStatusText');
        if (statusLabel) statusLabel.textContent = `Simulated Ride Status: ${rideStatus.replaceAll('_', ' ')}`;
        return;
      }
      if (this.vehicleMarker) this.map.removeLayer(this.vehicleMarker);
      const curLat = pLat + (dLat - pLat) * progress;
      const curLng = pLng + (dLng - pLng) * progress;
      const icon = window.L.divIcon({
        className: 'wayon-sim-cab',
        html: `<div style="background:#F07832;color:#fff;padding:4px 8px;border-radius:999px;font-size:11px;font-weight:700;border:2px solid #fff;box-shadow:0 2px 8px rgba(0,0,0,.25);white-space:nowrap;">WAYON (Sim)</div>`,
        iconSize: [86, 26],
        iconAnchor: [43, 13]
      });
      this.vehicleMarker = window.L.marker([curLat, curLng], { icon }).addTo(this.map);
      const statusLabel = document.getElementById('mapStatusText');
      if (statusLabel) {
        statusLabel.textContent = `Simulated vehicle movement (${Math.round(progress * 100)}%) — Demo tracking only, not live driver GPS.`;
      }
    }
  };

  mapCtrl.init();

  function setPickup(loc) {
    state.pickup = loc;
    document.getElementById('pickupInput').value = loc.name;
    mapCtrl.updateRoute();
    maybeEstimateFare();
  }

  function setDestination(loc) {
    state.destination = loc;
    document.getElementById('destinationInput').value = loc.name;
    mapCtrl.updateRoute();
    maybeEstimateFare();
  }

  function bindLocationSearch(inputId, dropdownId, onSelect) {
    const input = document.getElementById(inputId);
    const dropdown = document.getElementById(dropdownId);

    const renderList = (q) => {
      const term = (q || '').trim().toLowerCase();
      const matches = locations.filter(l =>
        !term || l.name.toLowerCase().includes(term) || l.area.toLowerCase().includes(term)
      );
      if (matches.length === 0 && term.length >= 3) {
        dropdown.innerHTML = `
          <div class="suggestion-item" data-manual="1">
            <span class="suggestion-name">Use manual location: "${esc(q.trim())}"</span>
            <span class="suggestion-area">Bengaluru custom pickup/drop point</span>
          </div>
        `;
      } else {
        dropdown.innerHTML = matches.map(l => `
          <div class="suggestion-item" data-id="${l.id}">
            <span class="suggestion-name">${esc(l.name)}</span>
            <span class="suggestion-area">${esc(l.area)}, ${esc(l.city)}</span>
          </div>
        `).join('');
      }
      dropdown.classList.remove('hidden');

      dropdown.querySelectorAll('.suggestion-item').forEach(item => {
        item.addEventListener('mousedown', (e) => {
          e.preventDefault();
          if (item.dataset.manual) {
            // Deterministic Bengaluru-central offset based on string hash so manual fallback always has valid distinct coords
            const text = input.value.trim();
            let hash = 0;
            for (let i = 0; i < text.length; i++) hash = ((hash << 5) - hash) + text.charCodeAt(i);
            const dLat = ((Math.abs(hash) % 120) - 60) / 1000;
            const dLng = ((Math.abs(hash >> 4) % 120) - 60) / 1000;
            onSelect({ name: text, lat: 12.9716 + dLat, lng: 77.5946 + dLng });
          } else {
            const loc = locations.find(x => String(x.id) === item.dataset.id);
            if (loc) onSelect({ name: loc.name, lat: Number(loc.latitude), lng: Number(loc.longitude) });
          }
          dropdown.classList.add('hidden');
        });
      });
    };

    input.addEventListener('focus', () => renderList(input.value));
    input.addEventListener('input', () => renderList(input.value));
    input.addEventListener('blur', () => setTimeout(() => dropdown.classList.add('hidden'), 150));
  }

  async function maybeEstimateFare() {
    window.WayonUI.showAlert('bookingAlert', '');
    if (!state.pickup || !state.destination) return;
    if (state.pickup.name.trim().toLowerCase() === state.destination.name.trim().toLowerCase()) {
      window.WayonUI.showAlert('bookingAlert', 'Pickup and destination cannot be the same location.', 'error');
      document.getElementById('confirmBookingBtn').disabled = true;
      return;
    }

    try {
      const estimate = await window.WayonApi.request('/fares/estimate', {
        method: 'POST',
        body: {
          pickupName: state.pickup.name,
          pickupLat: state.pickup.lat,
          pickupLng: state.pickup.lng,
          destinationName: state.destination.name,
          destinationLat: state.destination.lat,
          destinationLng: state.destination.lng,
          promoCode: state.promoCode || null
        }
      });
      state.estimate = estimate;
      state.idempotencyKey = window.WayonUI.newIdempotencyKey('book');
      mapCtrl.updateRoute();
      renderCategoriesAndFare();
      document.getElementById('confirmBookingBtn').disabled = false;
    } catch (err) {
      window.WayonUI.showAlert('bookingAlert', err.message, 'error');
      document.getElementById('confirmBookingBtn').disabled = true;
    }
  }

  function renderCategoriesAndFare() {
    const listEl = document.getElementById('categoryList');
    const fareEl = document.getElementById('fareBreakdownBox');
    const promoMsgEl = document.getElementById('promoFeedback');
    if (!state.estimate || !state.estimate.categories) return;

    listEl.innerHTML = state.estimate.categories.map(cat => {
      const selected = cat.categoryCode === state.selectedCategory;
      return `
        <div class="category-option ${selected ? 'selected' : ''}" data-code="${esc(cat.categoryCode)}" tabindex="0" role="button">
          <img src="${window.WayonUI.vehicleSvgPath(cat.categoryCode)}" alt="${esc(cat.displayName)}">
          <div>
            <div class="category-name">${esc(cat.displayName)} · <span class="form-hint">${esc(cat.capacity)} seats</span></div>
            <div class="category-meta">${esc(cat.description)} · ${esc(cat.etaMinutes)} min away</div>
          </div>
          <div class="category-price">${window.WayonUI.formatCurrency(cat.finalFare)}</div>
        </div>
      `;
    }).join('');

    listEl.querySelectorAll('.category-option').forEach(el => {
      const choose = () => {
        state.selectedCategory = el.dataset.code;
        renderCategoriesAndFare();
      };
      el.addEventListener('click', choose);
      el.addEventListener('keydown', (e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); choose(); } });
    });

    const selectedItem = state.estimate.categories.find(c => c.categoryCode === state.selectedCategory)
      || state.estimate.categories[0];
    if (selectedItem) {
      state.selectedCategory = selectedItem.categoryCode;
      window.WayonFare.renderBreakdown(fareEl, selectedItem);
      if (state.promoCode) {
        promoMsgEl.textContent = selectedItem.promoMessage || '';
        promoMsgEl.style.color = selectedItem.promoApplied ? 'var(--success)' : 'var(--error)';
      } else {
        promoMsgEl.textContent = '';
      }
    }
  }

  async function enterTrackingMode(booking) {
    state.activeBooking = booking;
    state.pickup = { name: booking.pickupName, lat: Number(booking.pickupLat), lng: Number(booking.pickupLng) };
    state.destination = { name: booking.destinationName, lat: Number(booking.destinationLat), lng: Number(booking.destinationLng) };
    mapCtrl.updateRoute();

    document.getElementById('bookingFormPanel').classList.add('hidden');
    const trackingPanel = document.getElementById('trackingPanel');
    trackingPanel.classList.remove('hidden');

    const refresh = async () => {
      const updated = await window.WayonApi.request(`/bookings/${booking.id}`);
      await enterTrackingMode(updated);
    };

    window.WayonTracking.renderTrackingPanel(trackingPanel, booking, {
      mapController: mapCtrl,
      onRefresh: refresh,
      onAdvance: async () => {
        try {
          const updated = await window.WayonApi.request(`/bookings/${booking.id}/advance`, { method: 'POST' });
          window.WayonUI.showToast(`Ride updated: ${updated.rideStatus.replaceAll('_', ' ')}`, 'success');
          await enterTrackingMode(updated);
        } catch (err) {
          window.WayonUI.showToast(err.message, 'error');
        }
      },
      onCancel: async () => {
        const reason = window.prompt('Reason for cancellation (optional):', 'Change of plans');
        if (reason === null) return;
        try {
          const updated = await window.WayonApi.request(`/bookings/${booking.id}/cancel`, {
            method: 'POST',
            body: { reason }
          });
          window.WayonUI.showToast('Ride cancelled successfully.', 'warning');
          await enterTrackingMode(updated);
        } catch (err) {
          window.WayonUI.showToast(err.message, 'error');
        }
      }
    });
  }

  // Load seeded Bengaluru locations
  try {
    locations = await window.WayonApi.request('/locations', { auth: false });
  } catch {
    locations = [];
  }

  bindLocationSearch('pickupInput', 'pickupDropdown', setPickup);
  bindLocationSearch('destinationInput', 'destinationDropdown', setDestination);

  document.getElementById('swapLocationsBtn')?.addEventListener('click', () => {
    const prevPickup = state.pickup;
    const prevDest = state.destination;
    state.pickup = prevDest;
    state.destination = prevPickup;
    document.getElementById('pickupInput').value = state.pickup ? state.pickup.name : '';
    document.getElementById('destinationInput').value = state.destination ? state.destination.name : '';
    mapCtrl.updateRoute();
    maybeEstimateFare();
  });

  document.getElementById('useGpsBtn')?.addEventListener('click', () => {
    if (!navigator.geolocation) {
      window.WayonUI.showToast('Geolocation is not supported by your browser.', 'warning');
      return;
    }
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        const { latitude, longitude } = pos.coords;
        setPickup({ name: `Current Location (${latitude.toFixed(4)}, ${longitude.toFixed(4)})`, lat: latitude, lng: longitude });
        window.WayonUI.showToast('Browser location applied as pickup.', 'success');
      },
      () => {
        window.WayonUI.showToast('Location permission denied. Please choose a location from the list.', 'warning');
      },
      { timeout: 6000 }
    );
  });

  document.getElementById('applyPromoBtn')?.addEventListener('click', () => {
    state.promoCode = document.getElementById('promoInput').value.trim().toUpperCase();
    maybeEstimateFare();
  });

  document.querySelectorAll('[data-payment-choice]').forEach(btn => {
    btn.addEventListener('click', () => {
      state.paymentMethod = btn.dataset.paymentChoice;
      document.querySelectorAll('[data-payment-choice]').forEach(b => b.classList.toggle('selected', b === btn));
    });
  });

  document.getElementById('confirmBookingBtn')?.addEventListener('click', async () => {
    if (state.submitting) return;
    window.WayonUI.showAlert('bookingAlert', '');

    if (!state.pickup || !state.destination) {
      window.WayonUI.showAlert('bookingAlert', 'Please select both pickup and destination locations.', 'error');
      return;
    }

    const btn = document.getElementById('confirmBookingBtn');
    state.submitting = true;
    btn.disabled = true;
    btn.textContent = 'Dispatching demo driver...';

    try {
      const booking = await window.WayonApi.request('/bookings', {
        method: 'POST',
        body: {
          pickupName: state.pickup.name,
          pickupLat: state.pickup.lat,
          pickupLng: state.pickup.lng,
          destinationName: state.destination.name,
          destinationLat: state.destination.lat,
          destinationLng: state.destination.lng,
          categoryCode: state.selectedCategory,
          paymentMethod: state.paymentMethod,
          promoCode: state.promoCode || null,
          idempotencyKey: state.idempotencyKey
        }
      });
      window.WayonUI.showToast(`Booking ${booking.bookingCode} confirmed!`, 'success');
      await enterTrackingMode(booking);
    } catch (err) {
      window.WayonUI.showAlert('bookingAlert', err.message, 'error');
    } finally {
      state.submitting = false;
      btn.disabled = false;
      btn.textContent = 'Confirm Booking';
    }
  });

  // Check URL params (?bookingId=... or ?pickup=...&destination=...)
  const params = new URLSearchParams(window.location.search);
  const existingId = params.get('bookingId');
  if (existingId) {
    try {
      const b = await window.WayonApi.request(`/bookings/${encodeURIComponent(existingId)}`);
      await enterTrackingMode(b);
      return;
    } catch (err) {
      window.WayonUI.showAlert('bookingAlert', err.message, 'error');
    }
  }

  const pName = params.get('pickup');
  const dName = params.get('destination');
  if (pName) {
    const found = locations.find(l => l.name.toLowerCase() === pName.toLowerCase());
    if (found) setPickup({ name: found.name, lat: Number(found.latitude), lng: Number(found.longitude) });
  } else if (locations.length >= 2) {
    setPickup({ name: locations[0].name, lat: Number(locations[0].latitude), lng: Number(locations[0].longitude) });
  }
  if (dName) {
    const found = locations.find(l => l.name.toLowerCase() === dName.toLowerCase());
    if (found) setDestination({ name: found.name, lat: Number(found.latitude), lng: Number(found.longitude) });
  } else if (locations.length >= 2) {
    setDestination({ name: locations[1].name, lat: Number(locations[1].latitude), lng: Number(locations[1].longitude) });
  }
})();
