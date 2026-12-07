// WAYON Fare Breakdown Renderer
window.WayonFare = {
  renderBreakdown(container, fareItem) {
    if (!container || !fareItem) return;
    const esc = window.WayonUI.escapeHtml;
    const fmt = window.WayonUI.formatCurrency;
    const discountRow = Number(fareItem.discountAmount) > 0
      ? `<div class="fare-row" style="color:var(--success);">
           <span>Promo Discount (${esc(fareItem.appliedPromoCode)})</span>
           <span>-${fmt(fareItem.discountAmount)}</span>
         </div>`
      : '';

    container.innerHTML = `
      <div class="fare-row">
        <span>Estimated Distance &amp; Time</span>
        <strong>${esc(fareItem.distanceKm)} km · ~${esc(fareItem.estimatedDurationMin)} min</strong>
      </div>
      <div class="fare-row">
        <span>Base Fare (${esc(fareItem.displayName)})</span>
        <span>${fmt(fareItem.baseFare)}</span>
      </div>
      <div class="fare-row">
        <span>Distance Charge</span>
        <span>${fmt(fareItem.distanceFare)}</span>
      </div>
      <div class="fare-row">
        <span>Estimated Ride Time Charge</span>
        <span>${fmt(fareItem.timeFare)}</span>
      </div>
      <div class="fare-row">
        <span>Platform Fee</span>
        <span>${fmt(fareItem.platformFee)}</span>
      </div>
      <div class="fare-row">
        <span>GST (5%)</span>
        <span>${fmt(fareItem.taxAmount)}</span>
      </div>
      ${discountRow}
      <div class="fare-row total">
        <span>Total Estimated Fare</span>
        <span>${fmt(fareItem.finalFare)}</span>
      </div>
    `;
  }
};
