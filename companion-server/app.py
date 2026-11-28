"""
Catrin Men's Barbershop — Python / Flask backend
Mirrors the Node.js API exactly, so you can run either server interchangeably.

Install:  pip install flask flask-cors
Run:      python app.py
          PORT=8080 python app.py

Endpoints:
  GET  /api/health
  GET  /api/services
  GET  /api/slots?date=YYYY-MM-DD
  GET  /api/bookings?date=&barber=&page=&limit=
  GET  /api/bookings/<id>
  POST /api/bookings          body: JSON { name?, phone, notes?, service, barber?, date, time }
  DELETE /api/bookings/<id>
"""

import json
import os
import re
import sys
import time
import random
import string
from datetime import datetime, timezone, date as date_type
from pathlib import Path

try:
    from flask import Flask, request, jsonify, send_from_directory, abort
    from flask_cors import CORS
except ImportError:
    sys.exit(
        "Missing dependencies — run:  pip install flask flask-cors\n"
        "Or install from requirements.txt:  pip install -r requirements.txt"
    )

# ─── CONFIG ──────────────────────────────────────────────────────────────────

BASE_DIR = Path(__file__).parent.resolve()
DB_FILE  = BASE_DIR / "bookings.json"
PORT     = int(os.environ.get("PORT", 6000))

SERVICES: dict[str, dict] = {
    "Corte clásico":    {"price": 25, "duration": "45 min"},
    "Corte + barba":    {"price": 40, "duration": "60 min"},
    "Arreglo de barba": {"price": 20, "duration": "30 min"},
    "Corte infantil":   {"price": 20, "duration": "45 min"},
}

BARBERS: list[str] = [
    "Sin preferencia", "Catrin", "Marco", "Javi", "Diego", "Rafa", "Leo"
]

TIMES: list[str] = [
    "10:00", "11:00", "12:00", "13:00", "14:00",
    "15:00", "16:00", "17:00", "18:00", "19:00", "20:00",
]

START_TIME = time.time()

# ─── FLASK APP ───────────────────────────────────────────────────────────────

app = Flask(__name__, static_folder=str(BASE_DIR), static_url_path="")
CORS(app)  # allow all origins (matches the Node CORS headers)

# ─── DB HELPERS ──────────────────────────────────────────────────────────────

def read_bookings() -> list[dict]:
    try:
        raw = DB_FILE.read_text(encoding="utf-8")
        data = json.loads(raw)
        return data if isinstance(data, list) else []
    except Exception:
        return []


def write_bookings(bookings: list[dict]) -> None:
    DB_FILE.write_text(
        json.dumps(bookings, indent=2, ensure_ascii=False) + "\n",
        encoding="utf-8",
    )


def today_local_iso() -> str:
    return datetime.now().strftime("%Y-%m-%d")


def generate_id() -> str:
    ts  = format(int(time.time() * 1000), "x")          # hex timestamp
    rnd = "".join(random.choices(string.ascii_lowercase + string.digits, k=5))
    return f"b-{ts}-{rnd}"


# ─── VALIDATION ──────────────────────────────────────────────────────────────

DATE_RE  = re.compile(r"^\d{4}-\d{2}-\d{2}$")


def validate_booking(data: dict) -> tuple[list[str], dict]:
    errors: list[str] = []

    raw_name = str(data.get("name",    "")).strip()
    phone    = str(data.get("phone",   "")).strip()
    digits   = re.sub(r"\D", "", phone)
    name     = raw_name or (f"Cliente {digits[-4:]}" if len(digits) >= 7 else "")
    notes    = str(data.get("notes",   "")).strip()
    service  = str(data.get("service", ""))
    barber   = str(data.get("barber",  "Sin preferencia"))
    date     = str(data.get("date",    ""))
    time_    = str(data.get("time",    ""))

    if not name or len(name) > 70:
        errors.append("Ingresa tu teléfono (al menos 7 dígitos) o tu nombre.")
    if phone and (len(digits) < 7 or len(phone) > 25):
        errors.append("Teléfono inválido (mínimo 7 dígitos).")
    if service not in SERVICES:
        errors.append("Servicio inválido.")
    if barber not in BARBERS:
        errors.append("Barbero inválido.")
    if not DATE_RE.match(date):
        errors.append("Fecha inválida (YYYY-MM-DD).")
    else:
        if date < today_local_iso():
            errors.append("La fecha no puede ser pasada.")
        try:
            weekday = datetime.strptime(date, "%Y-%m-%d").weekday()  # Mon=0, Sun=6
            if weekday == 6:
                errors.append("No hay atención los domingos.")
        except ValueError:
            errors.append("Fecha no válida.")
    if time_ not in TIMES:
        errors.append("Horario inválido.")

    booking = dict(name=name, phone=phone, notes=notes,
                   service=service, barber=barber, date=date, time=time_)
    return errors, booking


# ─── API ROUTES ───────────────────────────────────────────────────────────────

@app.get("/api/health")
def health():
    return jsonify({
        "ok":      True,
        "service": "catrin-barbershop",
        "python":  sys.version.split()[0],
        "uptime":  int(time.time() - START_TIME),
    })


@app.get("/api/services")
def services():
    return jsonify({"services": SERVICES, "barbers": BARBERS, "times": TIMES})


@app.get("/api/slots")
def slots():
    date = request.args.get("date", "")
    if not date or not DATE_RE.match(date):
        return jsonify({"error": "Provide ?date=YYYY-MM-DD"}), 400

    bookings  = read_bookings()
    booked    = {b["time"]: b["name"] for b in bookings if b.get("date") == date}

    slot_list = [
        {"time": t, "available": t not in booked, **({"bookedBy": "—"} if t in booked else {})}
        for t in TIMES
    ]
    return jsonify({"date": date, "slots": slot_list})


@app.get("/api/bookings")
def list_bookings():
    bookings = read_bookings()

    date_filter   = request.args.get("date")
    barber_filter = request.args.get("barber")
    if date_filter:   bookings = [b for b in bookings if b.get("date")   == date_filter]
    if barber_filter: bookings = [b for b in bookings if b.get("barber") == barber_filter]

    page  = max(1, int(request.args.get("page",  "1")))
    limit = min(100, int(request.args.get("limit", "50")))
    total = len(bookings)
    pages = max(1, -(-total // limit))  # ceiling division
    slice_ = bookings[(page - 1) * limit : page * limit]

    return jsonify({"bookings": slice_, "total": total, "page": page, "pages": pages})


@app.get("/api/bookings/<booking_id>")
def get_booking(booking_id: str):
    bookings = read_bookings()
    found = next((b for b in bookings if b.get("id") == booking_id), None)
    if not found:
        return jsonify({"error": "Booking not found"}), 404
    return jsonify({"booking": found})


@app.post("/api/bookings")
def create_booking():
    data = request.get_json(silent=True)
    if data is None:
        return jsonify({"error": "Invalid JSON"}), 400

    errors, booking = validate_booking(data)
    if errors:
        return jsonify({"error": " ".join(errors)}), 400

    bookings = read_bookings()

    # Conflict check (same slot, accounting for "Sin preferencia")
    conflict = next((
        b for b in bookings
        if b.get("date") == booking["date"]
        and b.get("time") == booking["time"]
        and (
            booking["barber"] == "Sin preferencia"
            or b.get("barber") == "Sin preferencia"
            or b.get("barber") == booking["barber"]
        )
    ), None)
    if conflict:
        return jsonify({"error": "Ese horario ya está reservado. Elige otro."}), 409

    saved = {
        "id":        generate_id(),
        **booking,
        "price":     SERVICES[booking["service"]]["price"],
        "duration":  SERVICES[booking["service"]]["duration"],
        "status":    "pending",
        "createdAt": datetime.now(timezone.utc).isoformat(),
    }
    bookings.append(saved)
    write_bookings(bookings)
    return jsonify({"booking": saved}), 201


@app.delete("/api/bookings/<booking_id>")
def delete_booking(booking_id: str):
    bookings = read_bookings()
    idx = next((i for i, b in enumerate(bookings) if b.get("id") == booking_id), None)
    if idx is None:
        return jsonify({"error": "Booking not found"}), 404
    bookings.pop(idx)
    write_bookings(bookings)
    return "", 204


# ─── STATIC FILE SERVING ─────────────────────────────────────────────────────

BLOCKED = {
    "bookings.json", "server.js", "app.py",
    "requirements.txt", "package.json", "package-lock.json",
}


@app.get("/", defaults={"filename": "index.html"})
@app.get("/<path:filename>")
def serve_static(filename: str):
    # Security: block sensitive files
    base = Path(filename).name
    if base in BLOCKED or base.startswith(".") or base.endswith(".code-workspace"):
        abort(403)
    # Fall back to html.html if index.html doesn't exist
    if filename == "index.html" and not (BASE_DIR / "index.html").exists():
        filename = "html.html"
    return send_from_directory(str(BASE_DIR), filename)


# ─── ENTRY POINT ─────────────────────────────────────────────────────────────

if __name__ == "__main__":
    print(f"\n✂️  Catrin Men's Barbershop — Python / Flask")
    print(f"   http://localhost:{PORT}/\n")
    print(f"   API endpoints:")
    print(f"     GET  /api/health")
    print(f"     GET  /api/services")
    print(f"     GET  /api/slots?date=YYYY-MM-DD")
    print(f"     GET  /api/bookings[?date=&barber=&page=&limit=]")
    print(f"     GET  /api/bookings/<id>")
    print(f"     POST /api/bookings")
    print(f"     DELETE /api/bookings/<id>\n")
    app.run(host="0.0.0.0", port=PORT, debug=False)
