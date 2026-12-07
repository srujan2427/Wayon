// End-to-End Verification Script against running WAYON Frontend (5500) and Backend (8080)
import assert from 'node:assert/strict';

const FRONTEND = 'http://127.0.0.1:5500';
const API = 'http://127.0.0.1:8080/api';

async function checkStaticAsset(path) {
  const res = await fetch(`${FRONTEND}/${path}`);
  assert.equal(res.status, 200, `Expected 200 for ${path}, got ${res.status}`);
}

async function api(path, { method = 'GET', token = null, body = null } = {}) {
  const headers = { Accept: 'application/json' };
  if (body !== null) headers['Content-Type'] = 'application/json';
  if (token) headers.Authorization = `Bearer ${token}`;
  const res = await fetch(`${API}${path}`, {
    method,
    headers,
    body: body !== null ? JSON.stringify(body) : undefined
  });
  const text = await res.text();
  const data = text ? JSON.parse(text) : null;
  return { status: res.status, data };
}

async function run() {
  // 1. Verify all 9 HTML pages and assets load
  const pages = [
    'index.html', 'login.html', 'register.html', 'dashboard.html',
    'booking.html', 'rides.html', 'wallet.html', 'profile.html', 'safety.html',
    'css/style.css', 'css/auth.css', 'css/dashboard.css', 'css/booking.css', 'css/responsive.css',
    'js/config.js', 'js/i18n.js', 'js/api.js', 'js/auth.js', 'js/booking.js',
    'assets/wayon-logo.svg', 'assets/hero-cab.svg', 'assets/vehicles/bike.svg', 'assets/vehicles/prime.svg'
  ];
  for (const p of pages) {
    await checkStaticAsset(p);
  }
  console.log(`[PASS] Verified ${pages.length} frontend pages and static assets`);

  // 2. Verify backend health + MySQL connection
  const health = await api('/health');
  assert.equal(health.status, 200);
  assert.equal(health.data.status, 'UP');
  assert.equal(health.data.database, 'CONNECTED');
  console.log('[PASS] Backend /api/health UP and connected to MySQL');

  // 3. Register + Login + Protected Route check
  const suffix = Date.now().toString().slice(-7);
  const email = `e2e_${suffix}@wayon-demo.in`;
  const mobile = `97${suffix.padStart(8, '0').slice(0, 8)}`;
  const pw = 'WayonE2E@2026';

  const unauthDash = await api('/dashboard');
  assert.equal(unauthDash.status, 401);

  const reg = await api('/auth/register', {
    method: 'POST',
    body: { fullName: 'E2E Rider', email, mobileNumber: mobile, password: pw, confirmPassword: pw }
  });
  assert.equal(reg.status, 201);
  assert.ok(reg.data.token);

  const login = await api('/auth/login', {
    method: 'POST',
    body: { identifier: mobile, password: pw }
  });
  assert.equal(login.status, 200);
  const token = login.data.token;
  console.log('[PASS] Registration, protected check (401), and mobile login');

  // 4. Locations, 7 Categories, Fare Estimate, Booking, Payment, Status Progression
  const locs = await api('/locations');
  assert.equal(locs.status, 200);
  assert.ok(locs.data.length >= 10);

  const cats = await api('/categories');
  assert.equal(cats.status, 200);
  assert.equal(cats.data.length, 7);

  const est = await api('/fares/estimate', {
    method: 'POST',
    token,
    body: {
      pickupName: 'Majestic',
      pickupLat: 12.9767,
      pickupLng: 77.5713,
      destinationName: 'MG Road',
      destinationLat: 12.9756,
      destinationLng: 77.6066,
      promoCode: 'WAYON10'
    }
  });
  assert.equal(est.status, 200);
  assert.equal(est.data.categories.length, 7);

  const booking = await api('/bookings', {
    method: 'POST',
    token,
    body: {
      pickupName: 'Majestic',
      pickupLat: 12.9767,
      pickupLng: 77.5713,
      destinationName: 'MG Road',
      destinationLat: 12.9756,
      destinationLng: 77.6066,
      categoryCode: 'MINI',
      paymentMethod: 'UPI',
      promoCode: 'WAYON10',
      idempotencyKey: `e2e-book-${suffix}`
    }
  });
  assert.equal(booking.status, 201);
  const bookingId = booking.data.id;

  const pay = await api('/payments', {
    method: 'POST',
    token,
    body: { bookingId, paymentMethod: 'UPI', simulateFailure: false, idempotencyKey: `e2e-pay-${suffix}` }
  });
  assert.equal(pay.status, 200);
  assert.equal(pay.data.status, 'SUCCESS');

  for (const expected of ['DRIVER_ARRIVING', 'DRIVER_ARRIVED', 'RIDE_STARTED', 'RIDE_COMPLETED']) {
    const adv = await api(`/bookings/${bookingId}/advance`, { method: 'POST', token });
    assert.equal(adv.status, 200);
    assert.equal(adv.data.rideStatus, expected);
  }
  console.log('[PASS] Locations, 7 categories, fare estimate, booking, UPI payment, and full ride completion');

  // 5. Logout invalidates token
  const out = await api('/auth/logout', { method: 'POST', token });
  assert.equal(out.status, 200);
  const afterOut = await api('/profile', { token });
  assert.equal(afterOut.status, 401);
  console.log('[PASS] Server-side logout invalidates JWT');
}

run().catch((err) => {
  console.error(err);
  process.exit(1);
});
