import json
import time
import urllib.error
import urllib.request

FRONTEND = "http://127.0.0.1:5500"
API = "http://127.0.0.1:8080/api"


def check_static(path: str):
    with urllib.request.urlopen(f"{FRONTEND}/{path}", timeout=5) as resp:
        assert resp.status == 200, f"Expected 200 for {path}, got {resp.status}"
        data = resp.read()
        assert len(data) > 0, f"Empty asset for {path}"


def api(path: str, method: str = "GET", token: str | None = None, body: dict | None = None):
    headers = {"Accept": "application/json"}
    raw = None
    if body is not None:
        headers["Content-Type"] = "application/json"
        raw = json.dumps(body).encode("utf-8")
    if token:
        headers["Authorization"] = f"Bearer {token}"

    req = urllib.request.Request(f"{API}{path}", data=raw, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=10) as resp:
            text = resp.read().decode("utf-8")
            return resp.status, (json.loads(text) if text else None)
    except urllib.error.HTTPError as e:
        text = e.read().decode("utf-8")
        return e.code, (json.loads(text) if text else None)


def main():
    pages = [
        "index.html", "login.html", "register.html", "dashboard.html",
        "booking.html", "rides.html", "wallet.html", "profile.html", "safety.html",
        "css/style.css", "css/auth.css", "css/dashboard.css", "css/booking.css", "css/responsive.css",
        "js/config.js", "js/i18n.js", "js/api.js", "js/auth.js", "js/dashboard.js",
        "js/booking.js", "js/fare.js", "js/tracking.js", "js/payment.js", "js/rides.js",
        "js/wallet.js", "js/profile.js", "js/safety.js",
        "assets/wayon-logo.svg", "assets/hero-cab.svg",
        "assets/vehicles/bike.svg", "assets/vehicles/auto.svg", "assets/vehicles/mini.svg",
        "assets/vehicles/sedan.svg", "assets/vehicles/suv.svg", "assets/vehicles/xl.svg",
        "assets/vehicles/prime.svg"
    ]
    for p in pages:
        check_static(p)
    print(f"[PASS] Verified all {len(pages)} frontend pages, stylesheets, scripts, and SVGs")

    st, health = api("/health")
    assert st == 200 and health["status"] == "UP" and health["database"] == "CONNECTED"
    print("[PASS] Backend /api/health UP and connected to MySQL")

    suffix = str(int(time.time() * 1000))[-7:]
    email = f"e2e_{suffix}@wayon-demo.in"
    mobile = f"97{suffix.zfill(8)[:8]}"
    pw = "WayonE2E@2026"

    st, _ = api("/dashboard")
    assert st == 401

    st, reg = api("/auth/register", "POST", body={
        "fullName": "E2E Rider",
        "email": email,
        "mobileNumber": mobile,
        "password": pw,
        "confirmPassword": pw,
    })
    assert st == 201 and reg["token"]

    st, login = api("/auth/login", "POST", body={"identifier": mobile, "password": pw})
    assert st == 200
    token = login["token"]
    print("[PASS] Registration, protected route check (401), and mobile login")

    st, locs = api("/locations")
    assert st == 200 and len(locs) >= 10
    st, cats = api("/categories")
    assert st == 200 and len(cats) == 7

    st, est = api("/fares/estimate", "POST", token=token, body={
        "pickupName": "Majestic", "pickupLat": 12.9767, "pickupLng": 77.5713,
        "destinationName": "MG Road", "destinationLat": 12.9756, "destinationLng": 77.6066,
        "promoCode": "WAYON10",
    })
    assert st == 200 and len(est["categories"]) == 7

    st, booking = api("/bookings", "POST", token=token, body={
        "pickupName": "Majestic", "pickupLat": 12.9767, "pickupLng": 77.5713,
        "destinationName": "MG Road", "destinationLat": 12.9756, "destinationLng": 77.6066,
        "categoryCode": "MINI", "paymentMethod": "UPI", "promoCode": "WAYON10",
        "idempotencyKey": f"e2e-book-{suffix}",
    })
    assert st == 201
    bid = booking["id"]

    st, pay = api("/payments", "POST", token=token, body={
        "bookingId": bid, "paymentMethod": "UPI", "simulateFailure": False,
        "idempotencyKey": f"e2e-pay-{suffix}",
    })
    assert st == 200 and pay["status"] == "SUCCESS"

    for expected in ["DRIVER_ARRIVING", "DRIVER_ARRIVED", "RIDE_STARTED", "RIDE_COMPLETED"]:
        st, adv = api(f"/bookings/{bid}/advance", "POST", token=token)
        assert st == 200 and adv["rideStatus"] == expected
    print("[PASS] Locations, 7 categories, fare estimate, booking, UPI payment, and full ride completion")

    st, _ = api("/auth/logout", "POST", token=token)
    assert st == 200
    st, _ = api("/profile", token=token)
    assert st == 401
    print("[PASS] Server-side logout invalidates JWT")


if __name__ == "__main__":
    main()
