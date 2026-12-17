"""Small Requests client for the EVENTO REST API."""
import argparse
import getpass
import json
import os
import sys
from pathlib import Path

import requests


class EventoError(RuntimeError):
    def __init__(self, status, message):
        self.status = status
        super().__init__(f"HTTP {status}: {message}")


class EventoClient:
    def __init__(self, base_url="http://localhost:8080/api", email=None, password=None):
        self.base_url = base_url.rstrip("/")
        self.http = requests.Session()
        self.http.headers["Accept"] = "application/json"
        if email is not None:
            if password is None:
                raise ValueError("A password is required with an email address")
            self.http.auth = (email, password)

    def request(self, method, path, *, payload=None, params=None):
        response = self.http.request(method, self.base_url + path, json=payload, params=params, timeout=15)
        if response.status_code >= 400:
            try:
                message = response.json().get("message", response.reason)
            except ValueError:
                message = response.reason
            raise EventoError(response.status_code, message)
        return response.status_code, None if response.status_code == 204 else response.json()

    def venues(self, **params):
        return self.request("GET", "/venues", params=params)

    def create_venue(self, venue):
        return self.request("POST", "/venues", payload=venue)

    def events(self, **params):
        return self.request("GET", "/events", params=params)

    def create_event(self, event):
        return self.request("POST", "/events", payload=event)

    def sessions(self, **params):
        return self.request("GET", "/sessions", params=params)

    def create_reservation(self, session_id, seat_ids):
        return self.request("POST", "/reservations", payload={"sessionId": session_id, "seatIds": seat_ids})


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--url", default=os.getenv("EVENTO_API", "http://localhost:8080/api"))
    parser.add_argument("--email", default=os.getenv("EVENTO_EMAIL"))
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("venues").add_argument("--search", default="")
    commands.add_parser("events").add_argument("--search", default="")
    commands.add_parser("sessions").add_argument("--event", type=int)
    commands.add_parser("create-venue").add_argument("file", type=Path)
    commands.add_parser("create-event").add_argument("file", type=Path)
    reserve = commands.add_parser("reserve")
    reserve.add_argument("session_id", type=int)
    reserve.add_argument("seat_ids", type=int, nargs="+")
    args = parser.parse_args()

    try:
        password = os.getenv("EVENTO_PASSWORD")
        if args.email and password is None:
            password = getpass.getpass("EVENTO password: ")
        client = EventoClient(args.url, args.email, password)
        match args.command:
            case "venues":
                result = client.venues(q=args.search)
            case "events":
                result = client.events(q=args.search)
            case "sessions":
                result = client.sessions(eventId=args.event)
            case "create-venue":
                result = client.create_venue(json.loads(args.file.read_text(encoding="utf-8")))
            case "create-event":
                result = client.create_event(json.loads(args.file.read_text(encoding="utf-8")))
            case "reserve":
                result = client.create_reservation(args.session_id, args.seat_ids)
        status, body = result
        print(f"HTTP {status}")
        print(json.dumps(body, indent=2, ensure_ascii=False))
        return 0
    except (EventoError, requests.RequestException, OSError, ValueError) as error:
        print(error, file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
