// Catrin Men's Barbershop — Node.js backend (zero dependencies)
// Serves the static frontend and exposes a REST API on localhost:3000.
//
// Endpoints:
//   GET  /api/health                        → { ok, service, uptime }
//   GET  /api/services                      → { services, barbers, times }
//   GET  /api/slots?date=YYYY-MM-DD         → { date, slots: [{time, available, bookedBy?}] }
//   GET  /api/bookings?date=&barber=&page=  → { bookings, total, page, pages }
//   POST /api/bookings                      → 201 { booking }
//   GET  /api/bookings/:id                  → { booking }
//   DELETE /api/bookings/:id               → 204
//
// Run:  node server.js
//       PORT=8080 node server.js

"use strict";

const http = require("http");
const fs   = require("fs");
const path = require("path");

const PORT    = Number(process.env.PORT || 6000);
const ROOT    = __dirname;
const DB_FILE = path.join(ROOT, "bookings.json");

// ─── DATA ────────────────────────────────────────────────────────────────────

const SERVICES = {
  "Corte clásico":    { price: 25, duration: "45 min" },
  "Corte + barba":    { price: 40, duration: "60 min" },
  "Arreglo de barba": { price: 20, duration: "30 min" },
  "Corte infantil":   { price: 20, duration: "45 min" },
};

const BARBERS = ["Sin preferencia", "Catrin", "Marco", "Javi", "Diego", "Rafa", "Leo"];

const TIMES = [
  "10:00", "11:00", "12:00", "13:00", "14:00",
  "15:00", "16:00", "17:00", "18:00", "19:00", "20:00",
];

const MIME = {
  ".html": "text/html; charset=utf-8",
  ".css":  "text/css; charset=utf-8",
  ".js":   "text/javascript; charset=utf-8",
  ".json": "application/json; charset=utf-8",
  ".png":  "image/png",
  ".jpg":  "image/jpeg",
  ".jpeg": "image/jpeg",
  ".svg":  "image/svg+xml",
  ".ico":  "image/x-icon",
  ".woff2":"font/woff2",
};

const BLOCKED = new Set([
  "bookings.json", "server.js", "app.py",
  "requirements.txt", "package.json", "package-lock.json",
]);

// ─── DB HELPERS ──────────────────────────────────────────────────────────────

function readBookings() {
  try {
    const raw  = fs.readFileSync(DB_FILE, "utf8");
    const data = JSON.parse(raw);
    return Array.isArray(data) ? data : [];
  } catch { return []; }
}

function writeBookings(bookings) {
  fs.writeFileSync(DB_FILE, JSON.stringify(bookings, null, 2) + "\n", "utf8");
}

function todayLocalISO() {
  const now   = new Date();
  const local = new Date(now.getTime() - now.getTimezoneOffset() * 60000);
  return local.toISOString().slice(0, 10);
}

function generateId() {
  return `b-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 7)}`;
}

// ─── VALIDATION ──────────────────────────────────────────────────────────────

function validateBooking(input) {
  const errors  = [];
  const rawName = String(input.name    || "").trim();
  const phone   = String(input.phone   || "").trim();
  const digits  = phone.replace(/\D/g, "");
  const name    = rawName || (digits.length >= 7 ? `Cliente ${digits.slice(-4)}` : "");
  const notes   = String(input.notes   || "").trim();
  const service = String(input.service || "");
  const barber  = String(input.barber  || "Sin preferencia");
  const date    = String(input.date    || "");
  const time    = String(input.time    || "");

  if (!name || name.length > 70)
    errors.push("Ingresa tu teléfono (al menos 7 dígitos) o tu nombre.");
  if (phone && (digits.length < 7 || phone.length > 25))
    errors.push("Teléfono inválido (mínimo 7 dígitos).");
  if (!SERVICES[service])
    errors.push("Servicio inválido.");
  if (!BARBERS.includes(barber))
    errors.push("Barbero inválido.");
  if (!/^\d{4}-\d{2}-\d{2}$/.test(date))
    errors.push("Fecha inválida (YYYY-MM-DD).");
  else {
    if (date < todayLocalISO())
      errors.push("La fecha no puede ser pasada.");
    const weekday = new Date(`${date}T12:00:00`).getDay();
    if (weekday === 0)
      errors.push("No hay atención los domingos.");
  }
  if (!TIMES.includes(time))
    errors.push("Horario inválido.");

  return {
    errors,
    booking: { name, phone, notes, service, barber, date, time },
  };
}

// ─── HTTP HELPERS ─────────────────────────────────────────────────────────────

function sendJson(res, status, payload) {
  const body = JSON.stringify(payload);
  res.writeHead(status, {
    "Content-Type":  "application/json; charset=utf-8",
    "Content-Length": Buffer.byteLength(body),
    "Access-Control-Allow-Origin":  "*",
    "Access-Control-Allow-Methods": "GET, POST, DELETE, OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type",
  });
  res.end(body);
}

function readBody(req) {
  return new Promise((resolve, reject) => {
    let body = "";
    req.on("data", chunk => { body += chunk; if (body.length > 1e6) req.destroy(); });
    req.on("end",  ()    => resolve(body));
    req.on("error", reject);
  });
}

// ─── ROUTE HELPERS ───────────────────────────────────────────────────────────

function idFromPath(pathname, prefix) {
  // e.g. pathname=/api/bookings/abc  prefix=/api/bookings/
  return pathname.startsWith(prefix) ? pathname.slice(prefix.length) : null;
}

// ─── STATIC FILE SERVING ─────────────────────────────────────────────────────

function serveStatic(req, res) {
  const urlPath = decodeURIComponent(req.url.split("?")[0]);
  let filePath  = path.join(ROOT, urlPath === "/" ? "index.html" : urlPath.slice(1));
  const base    = path.basename(filePath);

  if (BLOCKED.has(base) || base.endsWith(".code-workspace") || base.startsWith(".")) {
    res.writeHead(403, { "Content-Type": "text/plain; charset=utf-8" });
    res.end("Forbidden");
    return;
  }
  if (!filePath.startsWith(ROOT)) {
    res.writeHead(403);
    res.end("Forbidden");
    return;
  }
  // "/" → index.html, fall back to html.html for compatibility
  if (urlPath === "/" && !fs.existsSync(filePath) && fs.existsSync(path.join(ROOT, "html.html"))) {
    filePath = path.join(ROOT, "html.html");
  }

  fs.stat(filePath, (err, stat) => {
    if (err || !stat.isFile()) {
      res.writeHead(404, { "Content-Type": "text/plain; charset=utf-8" });
      res.end("Not found");
      return;
    }
    const ct = MIME[path.extname(filePath).toLowerCase()] || "application/octet-stream";
    res.writeHead(200, { "Content-Type": ct, "Cache-Control": "no-cache" });
    fs.createReadStream(filePath).pipe(res);
  });
}

// ─── REQUEST HANDLER ─────────────────────────────────────────────────────────

const server = http.createServer(async (req, res) => {
  const url      = new URL(req.url, `http://localhost:${PORT}`);
  const { pathname } = url;
  const method   = req.method.toUpperCase();

  // CORS preflight
  if (method === "OPTIONS") {
    res.writeHead(204, {
      "Access-Control-Allow-Origin":  "*",
      "Access-Control-Allow-Methods": "GET, POST, DELETE, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type",
    });
    return res.end();
  }

  // ── GET /api/health ──────────────────────────────────────────────────────
  if (method === "GET" && pathname === "/api/health") {
    return sendJson(res, 200, {
      ok:      true,
      service: "catrin-barbershop",
      node:    process.version,
      uptime:  Math.floor(process.uptime()),
    });
  }

  // ── GET /api/services ────────────────────────────────────────────────────
  if (method === "GET" && pathname === "/api/services") {
    return sendJson(res, 200, { services: SERVICES, barbers: BARBERS, times: TIMES });
  }

  // ── GET /api/slots?date=YYYY-MM-DD ───────────────────────────────────────
  if (method === "GET" && pathname === "/api/slots") {
    const date = url.searchParams.get("date");
    if (!date || !/^\d{4}-\d{2}-\d{2}$/.test(date))
      return sendJson(res, 400, { error: "Provide ?date=YYYY-MM-DD" });

    const bookings  = readBookings();
    const bookedMap = {};
    bookings.filter(b => b.date === date).forEach(b => { bookedMap[b.time] = b.name; });

    const slots = TIMES.map(t => ({
      time:      t,
      available: !bookedMap[t],
      ...(bookedMap[t] ? { bookedBy: "—" } : {}),  // keep name private
    }));
    return sendJson(res, 200, { date, slots });
  }

  // ── GET /api/bookings ────────────────────────────────────────────────────
  if (method === "GET" && pathname === "/api/bookings") {
    let bookings = readBookings();

    const dateFilter   = url.searchParams.get("date");
    const barberFilter = url.searchParams.get("barber");
    if (dateFilter)   bookings = bookings.filter(b => b.date   === dateFilter);
    if (barberFilter) bookings = bookings.filter(b => b.barber === barberFilter);

    // Pagination
    const page  = Math.max(1, parseInt(url.searchParams.get("page") || "1", 10));
    const limit = Math.min(100, parseInt(url.searchParams.get("limit") || "50", 10));
    const total = bookings.length;
    const pages = Math.ceil(total / limit) || 1;
    const slice = bookings.slice((page - 1) * limit, page * limit);

    return sendJson(res, 200, { bookings: slice, total, page, pages });
  }

  // ── GET /api/bookings/:id ────────────────────────────────────────────────
  if (method === "GET" && pathname.startsWith("/api/bookings/")) {
    const id = idFromPath(pathname, "/api/bookings/");
    if (!id) return sendJson(res, 400, { error: "Missing id" });
    const bookings = readBookings();
    const found    = bookings.find(b => b.id === id);
    if (!found) return sendJson(res, 404, { error: "Booking not found" });
    return sendJson(res, 200, { booking: found });
  }

  // ── POST /api/bookings ───────────────────────────────────────────────────
  if (method === "POST" && pathname === "/api/bookings") {
    let input;
    try {
      input = JSON.parse(await readBody(req));
    } catch {
      return sendJson(res, 400, { error: "Invalid JSON" });
    }

    const { errors, booking } = validateBooking(input || {});
    if (errors.length) return sendJson(res, 400, { error: errors.join(" ") });

    const bookings = readBookings();
    // Conflict: same date + time (and optionally same barber when barber != "Sin preferencia")
    const conflict = bookings.find(b =>
      b.date === booking.date &&
      b.time === booking.time &&
      (booking.barber === "Sin preferencia" || b.barber === "Sin preferencia" || b.barber === booking.barber)
    );
    if (conflict)
      return sendJson(res, 409, { error: "Ese horario ya está reservado. Elige otro." });

    const saved = {
      id:        generateId(),
      ...booking,
      price:     SERVICES[booking.service].price,
      duration:  SERVICES[booking.service].duration,
      status:    "pending",
      createdAt: new Date().toISOString(),
    };
    bookings.push(saved);
    writeBookings(bookings);
    return sendJson(res, 201, { booking: saved });
  }

  // ── DELETE /api/bookings/:id ─────────────────────────────────────────────
  if (method === "DELETE" && pathname.startsWith("/api/bookings/")) {
    const id = idFromPath(pathname, "/api/bookings/");
    if (!id) return sendJson(res, 400, { error: "Missing id" });
    const bookings = readBookings();
    const idx      = bookings.findIndex(b => b.id === id);
    if (idx === -1) return sendJson(res, 404, { error: "Booking not found" });
    bookings.splice(idx, 1);
    writeBookings(bookings);
    res.writeHead(204, { "Access-Control-Allow-Origin": "*" });
    return res.end();
  }

  // ── Static files ─────────────────────────────────────────────────────────
  if (method === "GET") return serveStatic(req, res);

  res.writeHead(405, { "Content-Type": "text/plain; charset=utf-8" });
  res.end("Method Not Allowed");
});

server.listen(PORT, () => {
  console.log(`\n✂️  Catrin Men's Barbershop — Node.js`);
  console.log(`   http://localhost:${PORT}/\n`);
  console.log(`   API endpoints:`);
  console.log(`     GET  /api/health`);
  console.log(`     GET  /api/services`);
  console.log(`     GET  /api/slots?date=YYYY-MM-DD`);
  console.log(`     GET  /api/bookings[?date=&barber=&page=&limit=]`);
  console.log(`     GET  /api/bookings/:id`);
  console.log(`     POST /api/bookings`);
  console.log(`     DELETE /api/bookings/:id\n`);
});
