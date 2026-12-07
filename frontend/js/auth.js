// WAYON Authentication, Protected Route Guards, Navigation & Header Setup
window.WayonAuth = {
  isAuthenticated() {
    return Boolean(window.WayonApi.getToken());
  },

  async requireAuth() {
    if (!this.isAuthenticated()) {
      const next = encodeURIComponent(window.location.pathname.split('/').pop() || 'dashboard.html');
      window.location.href = `login.html?next=${next}`;
      return null;
    }
    try {
      const profile = await window.WayonApi.request('/profile');
      if (profile && profile.preferredLanguage) {
        const currentLang = localStorage.getItem('wayon_lang');
        if (!currentLang) {
          window.WayonI18n.setLang(profile.preferredLanguage);
        }
      }
      return profile;
    } catch (err) {
      return null;
    }
  },

  async logout() {
    try {
      await window.WayonApi.request('/auth/logout', { method: 'POST', skipAuthRedirect: true });
    } catch {
      // Clear local bearer token even if server session already expired
    } finally {
      window.WayonApi.clearAuth();
      window.location.href = 'login.html?loggedOut=1';
    }
  },

  initHeader(activePage) {
    const navLinks = document.getElementById('navLinks');
    const navActions = document.getElementById('navActions');
    const authed = this.isAuthenticated();

    if (navLinks) {
      if (authed && activePage !== 'index') {
        navLinks.innerHTML = `
          <a href="dashboard.html" class="nav-link ${activePage === 'dashboard' ? 'active' : ''}" data-i18n="nav_dashboard">Dashboard</a>
          <a href="booking.html" class="nav-link ${activePage === 'booking' ? 'active' : ''}" data-i18n="nav_book">Book Ride</a>
          <a href="rides.html" class="nav-link ${activePage === 'rides' ? 'active' : ''}" data-i18n="nav_rides">My Rides</a>
          <a href="wallet.html" class="nav-link ${activePage === 'wallet' ? 'active' : ''}" data-i18n="nav_wallet">Wallet</a>
          <a href="safety.html" class="nav-link ${activePage === 'safety' ? 'active' : ''}" data-i18n="nav_safety">Safety</a>
          <a href="profile.html" class="nav-link ${activePage === 'profile' ? 'active' : ''}" data-i18n="nav_profile">Profile</a>
        `;
      } else if (activePage === 'index') {
        navLinks.innerHTML = `
          <a href="#home" class="nav-link active" data-i18n="nav_home">Home</a>
          <a href="#about" class="nav-link" data-i18n="nav_about">About</a>
          <a href="#services" class="nav-link" data-i18n="nav_services">Services</a>
          <a href="#contact" class="nav-link" data-i18n="nav_contact">Contact</a>
          ${authed ? `<a href="dashboard.html" class="nav-link" data-i18n="nav_dashboard">Dashboard</a>` : ''}
        `;
      }
    }

    if (navActions) {
      const lang = window.WayonI18n.getLang();
      const langToggleHtml = `
        <div class="lang-toggle" role="group" aria-label="Language selector">
          <button type="button" class="lang-btn ${lang === 'en' ? 'active' : ''}" data-lang="en">EN</button>
          <button type="button" class="lang-btn ${lang === 'kn' ? 'active' : ''}" data-lang="kn">KN</button>
        </div>
      `;

      if (authed) {
        navActions.innerHTML = `
          ${langToggleHtml}
          <a href="booking.html" class="btn btn-primary btn-sm" data-i18n="nav_book">Book Ride</a>
          <button type="button" id="logoutBtn" class="btn btn-secondary btn-sm" data-i18n="nav_logout">Log Out</button>
        `;
        document.getElementById('logoutBtn')?.addEventListener('click', () => this.logout());
      } else {
        navActions.innerHTML = `
          ${langToggleHtml}
          <a href="login.html" class="btn btn-secondary btn-sm" data-i18n="nav_login">Log In</a>
          <a href="register.html" class="btn btn-primary btn-sm" data-i18n="nav_signup">Sign Up</a>
        `;
      }
    }

    document.querySelectorAll('.lang-btn').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const chosen = window.WayonI18n.setLang(btn.dataset.lang);
        if (this.isAuthenticated()) {
          try {
            await window.WayonApi.request('/profile/preferences', {
              method: 'PUT',
              body: { preferredLanguage: chosen },
              skipAuthRedirect: true
            });
          } catch {
            // Non-blocking preference sync
          }
        }
      });
    });

    const mobileBtn = document.getElementById('mobileMenuBtn');
    if (mobileBtn && navLinks) {
      mobileBtn.addEventListener('click', () => {
        navLinks.classList.toggle('open');
      });
    }

    window.WayonI18n.apply();
    window.WayonUI.initIcons();
  },

  initLoginPage() {
    this.initHeader('login');
    if (this.isAuthenticated()) {
      window.location.href = 'dashboard.html';
      return;
    }

    const params = new URLSearchParams(window.location.search);
    if (params.get('expired') === '1') {
      window.WayonUI.showAlert('authAlert', 'Your session has expired. Please log in again.', 'warning');
    } else if (params.get('registered') === '1') {
      window.WayonUI.showAlert('authAlert', 'Account created successfully! Please log in with your credentials.', 'success');
    } else if (params.get('loggedOut') === '1') {
      window.WayonUI.showAlert('authAlert', 'You have been logged out securely.', 'info');
    }

    const form = document.getElementById('loginForm');
    form?.addEventListener('submit', async (e) => {
      e.preventDefault();
      window.WayonUI.showAlert('authAlert', '');
      const identifier = document.getElementById('identifier').value.trim();
      const password = document.getElementById('password').value;
      const btn = document.getElementById('loginSubmitBtn');

      if (!identifier || !password) {
        window.WayonUI.showAlert('authAlert', 'Please enter your email or mobile number and password.', 'error');
        return;
      }

      btn.disabled = true;
      btn.textContent = 'Signing in...';
      try {
        const res = await window.WayonApi.request('/auth/login', {
          method: 'POST',
          auth: false,
          skipAuthRedirect: true,
          body: { identifier, password }
        });
        window.WayonApi.setToken(res.token);
        if (res.user?.preferredLanguage) {
          window.WayonI18n.setLang(res.user.preferredLanguage);
        }
        const next = params.get('next');
        window.location.href = next && /^[a-z0-9_-]+\.html$/i.test(next) ? next : 'dashboard.html';
      } catch (err) {
        window.WayonUI.showAlert('authAlert', err.message, 'error');
      } finally {
        btn.disabled = false;
        btn.textContent = 'Log In';
      }
    });
  },

  initRegisterPage() {
    this.initHeader('register');
    if (this.isAuthenticated()) {
      window.location.href = 'dashboard.html';
      return;
    }

    const pwInput = document.getElementById('password');
    const strengthFill = document.getElementById('pwStrengthFill');
    const strengthLabel = document.getElementById('pwStrengthLabel');

    pwInput?.addEventListener('input', () => {
      const val = pwInput.value;
      let score = 0;
      if (val.length >= 8) score++;
      if (/[A-Z]/.test(val)) score++;
      if (/[a-z]/.test(val)) score++;
      if (/\d/.test(val)) score++;
      if (/[^A-Za-z0-9]/.test(val)) score++;

      const pct = (score / 5) * 100;
      strengthFill.style.width = `${pct}%`;
      if (score <= 2) {
        strengthFill.style.backgroundColor = 'var(--error)';
        strengthLabel.textContent = 'Weak — add uppercase, lowercase, number, and symbol';
      } else if (score <= 4) {
        strengthFill.style.backgroundColor = 'var(--warning)';
        strengthLabel.textContent = 'Fair — almost strong';
      } else {
        strengthFill.style.backgroundColor = 'var(--success)';
        strengthLabel.textContent = 'Strong password';
      }
    });

    const form = document.getElementById('registerForm');
    form?.addEventListener('submit', async (e) => {
      e.preventDefault();
      window.WayonUI.showAlert('authAlert', '');

      const fullName = document.getElementById('fullName').value.trim();
      const email = document.getElementById('email').value.trim();
      const mobileNumber = document.getElementById('mobileNumber').value.trim();
      const password = document.getElementById('password').value;
      const confirmPassword = document.getElementById('confirmPassword').value;
      const btn = document.getElementById('registerSubmitBtn');

      if (!fullName || !email || !mobileNumber || !password || !confirmPassword) {
        window.WayonUI.showAlert('authAlert', 'Please fill in all required fields.', 'error');
        return;
      }
      if (password !== confirmPassword) {
        window.WayonUI.showAlert('authAlert', 'Password and confirm password do not match.', 'error');
        return;
      }

      btn.disabled = true;
      btn.textContent = 'Creating account...';
      try {
        const res = await window.WayonApi.request('/auth/register', {
          method: 'POST',
          auth: false,
          skipAuthRedirect: true,
          body: { fullName, email, mobileNumber, password, confirmPassword }
        });
        window.WayonApi.setToken(res.token);
        window.WayonUI.showAlert('authAlert', 'Account created! Redirecting to your dashboard...', 'success');
        setTimeout(() => {
          window.location.href = 'dashboard.html';
        }, 700);
      } catch (err) {
        window.WayonUI.showAlert('authAlert', err.message, 'error');
      } finally {
        btn.disabled = false;
        btn.textContent = 'Create WAYON Account';
      }
    });
  }
};
