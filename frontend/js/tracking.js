// WAYON Ride Tracking & Simulated Map Movement
window.WayonTracking = {
  STEPS: [
    { key: 'DRIVER_ASSIGNED', label: 'Driver Assigned' },
    { key: 'DRIVER_ARRIVING', label: 'Driver Arriving' },
    { key: 'DRIVER_ARRIVED', label: 'Driver Arrived at Pickup' },
    { key: 'RIDE_STARTED', label: 'Ride in Progress' },
    { key: 'RIDE_COMPLETED', label: 'Ride Completed' }
  ],

  progressForStatus(status) {
    switch (status) {
      case 'DRIVER_ASSIGNED': return 0.08;
      case 'DRIVER_ARRIVING': return 0.28;
      case 'DRIVER_ARRIVED': return 0.48;
      case 'RIDE_STARTED': return 0.78;
      case 'RIDE_COMPLETED': return 1.0;
      default: return 0;
    }
  },

  renderTrackingPanel(container, booking, { onAdvance, onCancel, onRefresh, mapController }) {
    if (!container || !booking) return;
    const esc = window.WayonUI.escapeHtml;
    const fmt = window.WayonUI.formatCurrency;

    const isClosed = booking.rideStatus === 'RIDE_COMPLETED' || booking.rideStatus === 'RIDE_CANCELLED';
    const canCancel = booking.rideStatus === 'DRIVER_ASSIGNED'
      || booking.rideStatus === 'DRIVER_ARRIVING'
      || booking.rideStatus === 'DRIVER_ARRIVED';

    const currentIdx = this.STEPS.findIndex(s => s.key === booking.rideStatus);

    const stepsHtml = booking.rideStatus === 'RIDE_CANCELLED'
      ? `<div class="alert alert-error"><strong>Ride Cancelled</strong> — ${esc(booking.cancellationReason || 'Cancelled by passenger')}</div>`
      : `<div class="tracking-stepper">
           ${this.STEPS.map((s, idx) => {
             const cls = idx < currentIdx ? 'done' : idx === currentIdx ? 'current' : '';
             const icon = idx < currentIdx ? '✓' : (idx + 1);
             return `<div class="step-row ${cls}">
               <span class="step-dot">${icon}</span>
               <span>${esc(s.label)}</span>
             </div>`;
           }).join('')}
         </div>`;

    container.innerHTML = `
      <div class="card">
        <div class="ride-item-head" style="margin-bottom:14px;">
          <div>
            <span class="badge badge-orange">Demo Dispatch Active</span>
            <h2 style="font-size:22px;margin-top:6px;">Booking ${esc(booking.bookingCode)}</h2>
          </div>
          <div style="text-align:right;">
            ${window.WayonUI.statusBadge(booking.rideStatus)}
            <div class="form-hint" style="margin-top:4px;">ETA ${esc(booking.etaMinutes)} mins · ${esc(booking.distanceKm)} km</div>
          </div>
        </div>

        <div class="driver-card" style="margin-bottom:16px;">
          <div>
            <div style="font-weight:700;font-size:15px;">${esc(booking.driver.fullName)}</div>
            <div class="form-hint">Rating: ${esc(booking.driver.rating)} ★ · ${esc(booking.driver.totalTrips)} demo trips · ${esc(booking.driver.phone)}</div>
          </div>
          <div style="text-align:right;">
            <div style="font-weight:700;">${esc(booking.vehicle.model)} (${esc(booking.vehicle.color)})</div>
            <span class="badge badge-neutral">${esc(booking.vehicle.registrationNumber)}</span>
          </div>
        </div>

        <div class="ride-route" style="margin-bottom:16px;">
          <div class="ride-point"><span class="dot-pickup"></span> <strong>Pickup:</strong> ${esc(booking.pickupName)}</div>
          <div class="ride-point"><span class="dot-drop"></span> <strong>Drop:</strong> ${esc(booking.destinationName)}</div>
        </div>

        ${stepsHtml}

        <div id="trackingPaymentSlot" style="margin:16px 0;"></div>

        <div style="display:flex;gap:10px;flex-wrap:wrap;margin-top:16px;">
          ${!isClosed ? `<button type="button" id="advanceRideBtn" class="btn btn-primary">Advance Demo Ride Status</button>` : ''}
          ${canCancel ? `<button type="button" id="cancelActiveRideBtn" class="btn btn-danger-outline">Cancel Ride</button>` : ''}
          <a href="rides.html" class="btn btn-secondary">View All Rides</a>
          <a href="booking.html" class="btn btn-soft">Book Another Ride</a>
        </div>
      </div>
    `;

    if (mapController) {
      mapController.showSimulatedVehicle(
        Number(booking.pickupLat), Number(booking.pickupLng),
        Number(booking.destinationLat), Number(booking.destinationLng),
        this.progressForStatus(booking.rideStatus),
        booking.rideStatus
      );
    }

    const paymentSlot = container.querySelector('#trackingPaymentSlot');
    window.WayonPayment.renderPaymentBox(paymentSlot, booking, onRefresh);

    container.querySelector('#advanceRideBtn')?.addEventListener('click', onAdvance);
    container.querySelector('#cancelActiveRideBtn')?.addEventListener('click', onCancel);
    window.WayonUI.initIcons();
  }
};
