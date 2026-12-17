"""Exercise the deployed API against a dedicated demo MySQL database."""
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timedelta
import base64
import os
from threading import Barrier
from uuid import uuid4
from zoneinfo import ZoneInfo

import requests

BASE = os.getenv("EVENTO_API", "http://localhost:8080/api").rstrip("/")
ADMIN = ("admin@evento.test", "AdminDemo!2026")
ORGANIZER = ("organizer@evento.test", "OrganizerDemo!2026")
CUSTOMER = ("customer@evento.test", "CustomerDemo!2026")


def call(method, path, expected, auth=None, data=None, raw=None, **kwargs):
    response = requests.request(method, BASE + path, auth=auth, json=data, data=raw, timeout=20, **kwargs)
    assert response.status_code == expected, (method, path, response.status_code, response.text[:600])
    return response.json() if response.content and response.headers.get("Content-Type", "").startswith("application/json") else None


def main():
    key = uuid4().hex[:8]
    zone = ZoneInfo(os.getenv("EVENTO_ZONE", "Africa/Tunis"))
    start = (datetime.now(zone) + timedelta(days=45)).replace(hour=20, minute=0, second=0, microsecond=0, tzinfo=None)
    customer_email = f"smoke-{key}@evento.test"
    customer = (customer_email, "SmokeDemo!2026")

    docs = requests.get(BASE.removesuffix("/api") + "/v3/api-docs", timeout=20)
    assert docs.status_code == 200
    assert docs.json()["components"]["securitySchemes"]["basicAuth"]["scheme"] == "basic"
    call("GET", "/auth/me", 401)
    call("GET", "/auth/me", 401, (CUSTOMER[0], "wrong-password"))
    call("GET", "/auth/me", 200, ADMIN)
    profile = call("POST", "/auth/register", 201, data={"name": "Smoke Customer", "email": customer_email, "password": customer[1]})
    assert profile["role"] == "CUSTOMER"
    call("PUT", "/auth/me", 200, customer, {"name": "Updated Smoke Customer"})
    call("POST", "/auth/logout", 204, customer)
    call("GET", "/dashboard/statistics", 403, customer)
    call("GET", "/users", 200, ADMIN)
    assert call("GET", f"/users/{profile['id']}", 200, ADMIN)["name"] == "Updated Smoke Customer"
    call("GET", "/venues", 406, headers={"Accept": "text/xml"})
    call("GET", "/venues/9223372036854775807", 404)
    call("POST", "/venues", 400, ADMIN, headers={"Content-Type": "application/json"}, raw="{bad")
    call("POST", "/venues", 400, ADMIN, {})
    print("PASS registration, profile, roles, Swagger, validation, JSON/XML negotiation")

    venue_input = {"name": f"Smoke Venue {key}", "type": "OPERA", "address": "Tunis",
                   "description": "Integration test venue", "capacity": 4, "status": "ACTIVE",
                   "equipment": "lighting, sound", "imageUrl": "", "hirePrice": 100}
    call("POST", "/venues", 403, ORGANIZER, venue_input)
    temporary = call("POST", "/venues", 201, ADMIN, venue_input)
    call("DELETE", f"/venues/{temporary['id']}", 204, ADMIN)
    venue = call("POST", "/venues", 201, ADMIN, venue_input)
    venue_id = venue["id"]
    call("PUT", f"/venues/{venue_id}", 200, ADMIN, {**venue_input, "description": "Updated venue"})
    assert call("GET", f"/venues/{venue_id}", 200)["description"] == "Updated venue"
    seat_data = {"venueId": venue_id, "rowLabel": "A", "seatNumber": 1, "category": "STANDARD"}
    first = call("POST", "/seats", 201, ADMIN, seat_data)["id"]
    call("POST", "/seats", 409, ADMIN, seat_data)
    second = call("POST", "/seats", 201, ADMIN, {**seat_data, "seatNumber": 2, "category": "VIP"})["id"]
    call("PUT", f"/seats/{second}", 200, ADMIN, {**seat_data, "seatNumber": 2, "priceOverride": 15})
    assert len(call("GET", f"/seats?venueId={venue_id}", 200, ADMIN)) == 2

    event_input = {"title": f"Smoke Performance {key}", "description": "MySQL integration test",
                   "category": "OPERA", "duration": 60, "posterUrl": ""}
    temporary_event = call("POST", "/events", 201, ORGANIZER, event_input)["id"]
    call("DELETE", f"/events/{temporary_event}", 204, ORGANIZER)
    event_id = call("POST", "/events", 201, ORGANIZER, event_input)["id"]
    call("GET", f"/events/{event_id}", 404)
    call("PUT", f"/events/{event_id}", 200, ORGANIZER, event_input)
    call("PATCH", f"/events/{event_id}/status", 409, ORGANIZER, {"status": "PUBLISHED"})
    rival = call("POST", "/auth/register", 201, data={"name": "Second Organizer", "email": f"rival-{key}@evento.test", "password": customer[1]})
    call("PATCH", f"/users/{rival['id']}/role", 200, ADMIN, {"role": "ORGANIZER"})
    rival_auth = (rival["email"], customer[1])
    call("PUT", f"/events/{event_id}", 403, rival_auth, event_input)
    assert not any(item["id"] == event_id for item in call("GET", "/events?manage=true", 200, rival_auth))

    query = {"audience": 2, "category": "OPERA", "date": start.date().isoformat(), "budget": 150, "equipment": "lighting"}
    assert any(item["venue"]["id"] == venue_id for item in call("GET", "/venues/recommendations", 200, ORGANIZER, params=query))
    session_input = {"eventId": event_id, "venueId": venue_id, "startsAt": start.isoformat(), "endsAt": (start + timedelta(hours=1)).isoformat(),
                     "status": "SCHEDULED", "standard": 10, "premium": 12, "vip": 14}
    session_id = call("POST", "/sessions", 201, ORGANIZER, session_input)["id"]
    call("PUT", f"/sessions/{session_id}", 200, ORGANIZER, session_input)
    competing_event = call("POST", "/events", 201, rival_auth, event_input)["id"]
    call("POST", "/sessions", 409, rival_auth, {**session_input, "eventId": competing_event})
    follow_on = {**session_input, "startsAt": (start + timedelta(hours=1)).isoformat(), "endsAt": (start + timedelta(hours=2)).isoformat()}
    next_id = call("POST", "/sessions", 201, ORGANIZER, follow_on)["id"]
    assert not any(item["venue"]["id"] == venue_id for item in call("GET", "/venues/recommendations", 200, ORGANIZER, params=query))
    call("POST", "/reservations", 409, CUSTOMER, {"sessionId": session_id, "seatIds": [first]})
    call("PATCH", f"/events/{event_id}/status", 200, ORGANIZER, {"status": "PUBLISHED"})
    assert call("GET", f"/events/{event_id}", 200)["status"] == "PUBLISHED"
    assert call("GET", "/events", 200, params={"q": key, "date": query["date"], "category": "OPERA"})[0]["id"] == event_id
    print("PASS venue and seat CRUD, event ownership and publication, scheduling and recommendations")

    def available(sid, seat_id):
        return next(s["available"] for s in call("GET", f"/sessions/{sid}/availability", 200) if s["id"] == seat_id)

    assert available(session_id, first)
    barrier = Barrier(2)
    booking_input = {"sessionId": session_id, "seatIds": [first, second]}
    def reserve(auth):
        barrier.wait(timeout=10)
        response = requests.post(BASE + "/reservations", json=booking_input, auth=auth, timeout=20)
        return response.status_code, response.json(), auth

    with ThreadPoolExecutor(2) as pool:
        results = list(pool.map(reserve, [CUSTOMER, customer]))
    assert sorted(status for status, _, _ in results) == [201, 409], results
    _, booking, winner = next(result for result in results if result[0] == 201)
    loser = customer if winner == CUSTOMER else CUSTOMER
    assert booking["total"] == 25 and len(booking["tickets"]) == 2
    assert not available(session_id, first) and available(next_id, first)
    ticket_code = booking["tickets"][0]
    ticket = call("GET", f"/tickets/{ticket_code}", 200, winner)
    assert base64.b64decode(ticket["qrCode"].split(",", 1)[1]).startswith(b"\x89PNG")
    call("GET", f"/tickets/{ticket_code}", 403, loser)
    assert call("GET", f"/tickets/verify/{ticket_code}", 200)["status"] == "VALID"
    call("PUT", f"/sessions/{session_id}", 409, ORGANIZER, session_input)
    path = f"/reservations/{booking['id']}/cancel"
    call("PATCH", path, 403, loser)
    assert call("PATCH", path, 200, winner)["status"] == "CANCELLED"
    call("PATCH", path, 200, winner)
    assert call("GET", f"/tickets/verify/{ticket_code}", 200)["status"] == "CANCELLED"
    assert available(session_id, first)
    rebook = call("POST", "/reservations", 201, loser, booking_input)
    call("PATCH", f"/events/{event_id}/status", 200, ORGANIZER, {"status": "CANCELLED"})
    assert call("GET", f"/reservations/{rebook['id']}", 200, loser)["status"] == "CANCELLED"
    assert call("GET", f"/tickets/verify/{rebook['tickets'][0]}", 200)["status"] == "CANCELLED"
    notification = next(n for n in call("GET", "/notifications", 200, loser) if n["message"].startswith("Event cancelled:"))
    assert call("PATCH", f"/notifications/{notification['id']}/read", 200, loser)["readAt"]
    call("GET", f"/sessions/{session_id}/availability", 404)
    assert call("GET", "/dashboard/statistics", 200, ADMIN)["revenue"] >= 0
    assert call("GET", "/dashboard/statistics", 200, ORGANIZER)["reservations"] >= 2
    call("DELETE", f"/users/{rival['id']}", 409, ADMIN)
    disposable = call("POST", "/auth/register", 201, data={"name": "Disposable", "email": f"delete-{key}@evento.test", "password": customer[1]})
    call("DELETE", f"/users/{disposable['id']}", 204, ADMIN)
    call("GET", f"/users/{disposable['id']}", 404, ADMIN)
    call("PUT", f"/venues/{venue_id}", 200, ADMIN, {**venue_input, "status": "INACTIVE"})
    print("PASS multi-seat race, session-scoped availability, QR, cancellation, rebooking, notifications and analytics")


if __name__ == "__main__":
    main()
