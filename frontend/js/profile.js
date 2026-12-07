// WAYON Profile Management, Password Change & Settings
(async function initProfilePage() {
  window.WayonAuth.initHeader('profile');
  const profile = await window.WayonAuth.requireAuth();
  if (!profile) return;

  function populate(p) {
    document.getElementById('profFullName').value = p.fullName || '';
    document.getElementById('profEmail').value = p.email || '';
    document.getElementById('profMobile').value = p.mobileNumber || '';
    document.getElementById('profCreatedAt').textContent = window.WayonUI.formatDateTime(p.createdAt);
    document.getElementById('prefLanguage').value = p.preferredLanguage || 'en';
    document.getElementById('prefRideNotif').checked = Boolean(p.notifyRideUpdates);
    document.getElementById('prefPromoNotif').checked = Boolean(p.notifyPromos);
  }

  populate(profile);

  document.getElementById('profileForm')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    window.WayonUI.showAlert('profileAlert', '');
    const btn = document.getElementById('saveProfileBtn');
    btn.disabled = true;
    try {
      const updated = await window.WayonApi.request('/profile', {
        method: 'PUT',
        body: {
          fullName: document.getElementById('profFullName').value.trim(),
          email: document.getElementById('profEmail').value.trim(),
          mobileNumber: document.getElementById('profMobile').value.trim()
        }
      });
      populate(updated);
      window.WayonUI.showAlert('profileAlert', 'Profile details updated successfully.', 'success');
    } catch (err) {
      window.WayonUI.showAlert('profileAlert', err.message, 'error');
    } finally {
      btn.disabled = false;
    }
  });

  document.getElementById('passwordForm')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    window.WayonUI.showAlert('passwordAlert', '');
    const currentPassword = document.getElementById('curPassword').value;
    const newPassword = document.getElementById('newPassword').value;
    const confirmPassword = document.getElementById('confirmNewPassword').value;

    if (newPassword !== confirmPassword) {
      window.WayonUI.showAlert('passwordAlert', 'New password and confirm password do not match.', 'error');
      return;
    }

    const btn = document.getElementById('savePasswordBtn');
    btn.disabled = true;
    try {
      await window.WayonApi.request('/profile/password', {
        method: 'PUT',
        body: { currentPassword, newPassword, confirmPassword }
      });
      document.getElementById('passwordForm').reset();
      window.WayonUI.showAlert('passwordAlert', 'Password changed successfully.', 'success');
    } catch (err) {
      window.WayonUI.showAlert('passwordAlert', err.message, 'error');
    } finally {
      btn.disabled = false;
    }
  });

  document.getElementById('preferencesForm')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    window.WayonUI.showAlert('prefAlert', '');
    const preferredLanguage = document.getElementById('prefLanguage').value;
    const notifyRideUpdates = document.getElementById('prefRideNotif').checked;
    const notifyPromos = document.getElementById('prefPromoNotif').checked;
    try {
      const updated = await window.WayonApi.request('/profile/preferences', {
        method: 'PUT',
        body: { preferredLanguage, notifyRideUpdates, notifyPromos }
      });
      window.WayonI18n.setLang(updated.preferredLanguage);
      window.WayonUI.showAlert('prefAlert', 'Preferences saved.', 'success');
    } catch (err) {
      window.WayonUI.showAlert('prefAlert', err.message, 'error');
    }
  });

  document.getElementById('profileLogoutBtn')?.addEventListener('click', () => window.WayonAuth.logout());
})();
