// WAYON Safety Centre: SOS Demo, Trusted Contacts CRUD & Trip Sharing
(async function initSafetyPage() {
  window.WayonAuth.initHeader('safety');
  const profile = await window.WayonAuth.requireAuth();
  if (!profile) return;

  const esc = window.WayonUI.escapeHtml;
  let contacts = [];
  let editingId = null;

  async function loadContacts() {
    try {
      contacts = await window.WayonApi.request('/safety/contacts');
      renderContacts();
    } catch (err) {
      window.WayonUI.showAlert('safetyAlert', err.message, 'error');
    }
  }

  function renderContacts() {
    const listEl = document.getElementById('trustedContactsList');
    if (!contacts || contacts.length === 0) {
      listEl.innerHTML = `<div class="empty-state"><p>No trusted contacts added yet. Add up to 5 contacts for quick trip sharing.</p></div>`;
      return;
    }
    listEl.innerHTML = contacts.map(c => `
      <div class="tx-row">
        <div>
          <strong>${esc(c.name)}</strong> <span class="badge badge-neutral">${esc(c.relationship)}</span>
          <div class="form-hint">+91 ${esc(c.phone)}</div>
        </div>
        <div style="display:flex;gap:8px;">
          <button type="button" class="btn btn-secondary btn-sm edit-contact-btn" data-id="${c.id}">Edit</button>
          <button type="button" class="btn btn-danger-outline btn-sm delete-contact-btn" data-id="${c.id}">Delete</button>
        </div>
      </div>
    `).join('');

    listEl.querySelectorAll('.edit-contact-btn').forEach(btn => {
      btn.addEventListener('click', () => {
        const c = contacts.find(x => x.id === Number(btn.dataset.id));
        if (!c) return;
        editingId = c.id;
        document.getElementById('contactName').value = c.name;
        document.getElementById('contactPhone').value = c.phone;
        document.getElementById('contactRelation').value = c.relationship;
        document.getElementById('saveContactBtn').textContent = 'Update Contact';
        document.getElementById('cancelEditContactBtn').classList.remove('hidden');
      });
    });

    listEl.querySelectorAll('.delete-contact-btn').forEach(btn => {
      btn.addEventListener('click', async () => {
        if (!window.confirm('Remove this trusted contact?')) return;
        try {
          await window.WayonApi.request(`/safety/contacts/${btn.dataset.id}`, { method: 'DELETE' });
          window.WayonUI.showToast('Trusted contact removed.', 'success');
          await loadContacts();
        } catch (err) {
          window.WayonUI.showToast(err.message, 'error');
        }
      });
    });
  }

  function resetContactForm() {
    editingId = null;
    document.getElementById('contactForm').reset();
    document.getElementById('saveContactBtn').textContent = 'Add Trusted Contact';
    document.getElementById('cancelEditContactBtn').classList.add('hidden');
  }

  document.getElementById('cancelEditContactBtn')?.addEventListener('click', resetContactForm);

  document.getElementById('contactForm')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    window.WayonUI.showAlert('safetyAlert', '');
    const payload = {
      name: document.getElementById('contactName').value.trim(),
      phone: document.getElementById('contactPhone').value.trim(),
      relationship: document.getElementById('contactRelation').value.trim()
    };

    try {
      if (editingId) {
        await window.WayonApi.request(`/safety/contacts/${editingId}`, { method: 'PUT', body: payload });
        window.WayonUI.showToast('Trusted contact updated.', 'success');
      } else {
        await window.WayonApi.request('/safety/contacts', { method: 'POST', body: payload });
        window.WayonUI.showToast('Trusted contact saved.', 'success');
      }
      resetContactForm();
      await loadContacts();
    } catch (err) {
      window.WayonUI.showAlert('safetyAlert', err.message, 'error');
    }
  });

  // SOS Demonstration button (Explicitly simulated — never contacts emergency services)
  document.getElementById('sosDemoBtn')?.addEventListener('click', () => {
    const statusBox = document.getElementById('sosDemoStatus');
    const names = contacts.length > 0
      ? contacts.map(c => `${c.name} (+91 ${c.phone})`).join(', ')
      : 'No trusted contacts saved yet';
    statusBox.classList.remove('hidden');
    statusBox.innerHTML = `
      <strong>SOS Demonstration Triggered (Simulated)</strong><br>
      <span>Note: This college project demonstration does NOT contact police or emergency services (112). In a live deployment, an alert would be sent to: ${esc(names)}.</span>
    `;
  });

  async function buildTripShareText() {
    try {
      const rides = await window.WayonApi.request('/bookings?status=ACTIVE');
      if (rides && rides.length > 0) {
        const r = rides[0];
        return `WAYON Trip Share (Demo): Passenger ${profile.fullName} | Booking ${r.bookingCode} | ${r.pickupName} -> ${r.destinationName} | Driver: ${r.driver.fullName} (${r.vehicle.model}, ${r.vehicle.registrationNumber}) | Status: ${r.rideStatus}`;
      }
    } catch {
      // Fallback share text below
    }
    return `WAYON Safety Check-In (Demo): ${profile.fullName} is using WAYON — Move your way.`;
  }

  document.getElementById('shareTripBtn')?.addEventListener('click', async () => {
    const text = await buildTripShareText();
    if (navigator.share) {
      try {
        await navigator.share({ title: 'WAYON Trip Details', text });
        return;
      } catch {
        // Fall through to clipboard copy
      }
    }
    try {
      await navigator.clipboard.writeText(text);
      window.WayonUI.showToast('Trip details copied to clipboard.', 'success');
    } catch {
      window.prompt('Copy your trip details:', text);
    }
  });

  document.getElementById('copyTripBtn')?.addEventListener('click', async () => {
    const text = await buildTripShareText();
    try {
      await navigator.clipboard.writeText(text);
      window.WayonUI.showToast('Trip details copied to clipboard.', 'success');
    } catch {
      window.prompt('Copy your trip details:', text);
    }
  });

  await loadContacts();
})();
