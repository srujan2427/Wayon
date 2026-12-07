// WAYON API Client & UI Utilities
window.WayonApi = {
  getToken() {
    return localStorage.getItem('wayon_token');
  },
  setToken(token) {
    if (token) {
      localStorage.setItem('wayon_token', token);
    } else {
      localStorage.removeItem('wayon_token');
    }
  },
  clearAuth() {
    localStorage.removeItem('wayon_token');
  },

  async request(path, options = {}) {
    const {
      method = 'GET',
      body = null,
      auth = true,
      skipAuthRedirect = false
    } = options;

    const headers = { 'Accept': 'application/json' };
    if (body !== null) {
      headers['Content-Type'] = 'application/json';
    }
    const token = this.getToken();
    if (auth && token) {
      headers['Authorization'] = `Bearer ${token}`;
    }

    let response;
    try {
      response = await fetch(`${window.WAYON_CONFIG.API_BASE_URL}${path}`, {
        method,
        headers,
        body: body !== null ? JSON.stringify(body) : undefined
      });
    } catch (networkErr) {
      throw new Error('Unable to connect to the WAYON server. Please check your internet connection and try again.');
    }

    let payload = null;
    const text = await response.text();
    if (text) {
      try {
        payload = JSON.parse(text);
      } catch {
        payload = { message: text };
      }
    }

    if (response.status === 401) {
      if (auth && !skipAuthRedirect) {
        this.clearAuth();
        const returnTo = encodeURIComponent(window.location.pathname.split('/').pop() || 'dashboard.html');
        window.location.href = `login.html?expired=1&next=${returnTo}`;
        throw new Error('Your session has expired. Redirecting to login...');
      }
    }

    if (!response.ok) {
      const msg = (payload && payload.message) || `Request failed (${response.status})`;
      const err = new Error(msg);
      err.status = response.status;
      err.code = payload && payload.code;
      err.fieldErrors = payload && payload.fieldErrors;
      throw err;
    }

    return payload;
  }
};

window.WayonUI = {
  escapeHtml(value) {
    if (value === null || value === undefined) return '';
    return String(value)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  },

  formatCurrency(amount) {
    const num = Number(amount || 0);
    return `Rs ${num.toFixed(2)}`;
  },

  formatDateTime(iso) {
    if (!iso) return '—';
    const d = new Date(iso);
    return d.toLocaleString('en-IN', {
      day: '2-digit',
      month: 'short',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    });
  },

  statusBadge(status) {
    const map = {
      DRIVER_ASSIGNED: ['Driver Assigned', 'badge-orange'],
      DRIVER_ARRIVING: ['Driver Arriving', 'badge-orange'],
      DRIVER_ARRIVED: ['Driver Arrived', 'badge-warning'],
      RIDE_STARTED: ['Ride Started', 'badge-orange'],
      RIDE_COMPLETED: ['Ride Completed', 'badge-success'],
      RIDE_CANCELLED: ['Ride Cancelled', 'badge-error'],
      PAID: ['Paid', 'badge-success'],
      SUCCESS: ['Success', 'badge-success'],
      PENDING: ['Pending', 'badge-warning'],
      FAILED: ['Failed', 'badge-error'],
      REFUNDED: ['Refunded', 'badge-neutral'],
      CANCELLED: ['Cancelled', 'badge-neutral'],
      CREDIT: ['Credit', 'badge-success'],
      DEBIT: ['Debit', 'badge-error'],
      REFUND: ['Refund', 'badge-orange'],
      REWARD: ['Reward', 'badge-success']
    };
    const [label, cls] = map[status] || [String(status || '—'), 'badge-neutral'];
    return `<span class="badge ${cls}">${this.escapeHtml(label)}</span>`;
  },

  vehicleSvgPath(categoryCode) {
    const code = String(categoryCode || 'mini').toLowerCase();
    return `assets/vehicles/${code}.svg`;
  },

  showAlert(containerId, message, type = 'error') {
    const el = document.getElementById(containerId);
    if (!el) return;
    if (!message) {
      el.className = 'alert hidden';
      el.textContent = '';
      return;
    }
    el.className = `alert alert-${type}`;
    el.textContent = message;
  },

  showToast(message, type = 'info') {
    let container = document.getElementById('toastContainer');
    if (!container) {
      container = document.createElement('div');
      container.id = 'toastContainer';
      container.className = 'toast-container';
      document.body.appendChild(container);
    }
    const toast = document.createElement('div');
    toast.className = `toast ${type}`;
    toast.textContent = message;
    container.appendChild(toast);
    setTimeout(() => {
      toast.remove();
    }, 3800);
  },

  initIcons() {
    if (window.lucide && typeof window.lucide.createIcons === 'function') {
      window.lucide.createIcons();
    }
  },

  newIdempotencyKey(prefix = 'idemp') {
    if (window.crypto && typeof window.crypto.randomUUID === 'function') {
      return `${prefix}-${window.crypto.randomUUID()}`;
    }
    return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`;
  }
};
