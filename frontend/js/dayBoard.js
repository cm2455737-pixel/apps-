const STATUS_LABELS = {
  pending_confirmation: "Pendiente",
  confirmed: "Confirmada",
  completed: "Completada",
  cancelled: "Cancelada",
  no_show: "No se presentó",
};

const REVENUE_STATUSES = new Set(["pending_confirmation", "confirmed", "completed"]);

export function initDayBoard({
  apiBase = "/api",
  timeZone = "America/Hermosillo",
  locale = "es-MX",
} = {}) {
  const form = document.querySelector("#day-board-form");
  const dateInput = document.querySelector("#day-board-date");
  const barberSelect = document.querySelector("#day-board-barber");
  const statusText = document.querySelector("#day-board-status");
  const summaryBox = document.querySelector("#day-board-summary");
  const listBox = document.querySelector("#day-board-list");
  const loader = document.querySelector("#day-board-loader");

  if (!form || !dateInput || !listBox) return null;

  let appointments = [];

  function todayInShopZone() {
    const parts = new Intl.DateTimeFormat("en-CA", {
      timeZone,
      year: "numeric",
      month: "2-digit",
      day: "2-digit",
    }).formatToParts(new Date());
    const map = Object.fromEntries(parts.map((part) => [part.type, part.value]));
    return `${map.year}-${map.month}-${map.day}`;
  }

  function formatTime(isoString) {
    const date = new Date(isoString);
    if (!isoString || Number.isNaN(date.getTime())) return "—";
    return date.toLocaleTimeString(locale, {
      timeZone,
      hour: "numeric",
      minute: "2-digit",
    });
  }

  function formatMoney(amount, currency = "USD") {
    const value = Number(amount);
    if (!Number.isFinite(value)) return "—";
    return new Intl.NumberFormat(locale, {
      style: "currency",
      currency: currency || "USD",
    }).format(value);
  }

  function setLoading(isLoading) {
    if (!loader) return;
    loader.classList.toggle("d-none", !isLoading);
    loader.classList.toggle("d-flex", isLoading);
  }

  function setStatus(message) {
    if (statusText) statusText.textContent = message || "";
  }

  function visibleAppointments() {
    const barber = barberSelect?.value || "all";
    if (barber === "all") return appointments;
    return appointments.filter((appt) => appt.barber_name === barber);
  }

  function renderSummary(rows) {
    if (!summaryBox) return;

    const counts = {
      total: rows.length,
      active: rows.filter((appt) =>
        ["pending_confirmation", "confirmed"].includes(appt.status)
      ).length,
      cancelled: rows.filter((appt) => appt.status === "cancelled").length,
    };
    const revenue = rows
      .filter((appt) => REVENUE_STATUSES.has(appt.status))
      .reduce((sum, appt) => sum + Number(appt.price_amount || 0), 0);
    const currency = rows.find((appt) => appt.currency)?.currency || "USD";

    const cards = [
      ["Citas del día", String(counts.total)],
      ["Activas", String(counts.active)],
      ["Canceladas", String(counts.cancelled)],
      ["Por cobrar", formatMoney(revenue, currency)],
    ];

    summaryBox.innerHTML = cards
      .map(
        ([label, value]) => `
          <div class="col-6 col-md-3">
            <div class="card border-0 h-100">
              <div class="card-body p-3">
                <p class="small text-body-secondary mb-1">${label}</p>
                <p class="h4 font-display mb-0">${value}</p>
              </div>
            </div>
          </div>
        `
      )
      .join("");
  }

  function renderList(rows) {
    listBox.innerHTML = "";

    if (!rows.length) {
      listBox.innerHTML = `
        <div class="alert alert-secondary mb-0">
          No hay citas para esta fecha${barberSelect?.value && barberSelect.value !== "all" ? " con ese barbero" : ""}.
        </div>
      `;
      return;
    }

    for (const appt of rows) {
      const card = document.createElement("article");
      card.className = "card border rounded-3 mb-3";
      const label = STATUS_LABELS[appt.status] || appt.status;
      card.innerHTML = `
        <div class="card-body p-3 p-md-4">
          <div class="d-flex flex-wrap justify-content-between align-items-start gap-2 mb-2">
            <div>
              <p class="h5 font-display mb-1">${formatTime(appt.starts_at)} – ${formatTime(appt.ends_at)}</p>
              <p class="mb-0 fw-semibold">${appt.customer_name}</p>
            </div>
            <span class="badge btn-catrin-gold">${label}</span>
          </div>
          <div class="row small text-body-secondary g-2">
            <div class="col-12 col-md-4">Servicio: <strong class="text-body">${appt.service_name}</strong> · ${appt.duration_minutes} min</div>
            <div class="col-12 col-md-4">Barbero: <strong class="text-body">${appt.barber_name}</strong></div>
            <div class="col-12 col-md-4">Teléfono: <strong class="text-body">${appt.phone_e164}</strong></div>
          </div>
          <div class="d-flex flex-wrap justify-content-between gap-2 mt-3 small">
            <span class="text-body-secondary">Folio ${appt.folio}</span>
            <span class="fw-semibold">${formatMoney(appt.price_amount, appt.currency)}</span>
          </div>
        </div>
      `;
      listBox.appendChild(card);
    }
  }

  function syncBarberOptions(rows) {
    if (!barberSelect) return;
    const current = barberSelect.value || "all";
    const names = [...new Set(rows.map((appt) => appt.barber_name))].sort((a, b) =>
      a.localeCompare(b, locale)
    );
    barberSelect.innerHTML = `<option value="all">Todos los barberos</option>`;
    for (const name of names) {
      const option = document.createElement("option");
      option.value = name;
      option.textContent = name;
      barberSelect.appendChild(option);
    }
    barberSelect.value = names.includes(current) || current === "all" ? current : "all";
  }

  function paint() {
    const rows = visibleAppointments();
    renderSummary(rows);
    renderList(rows);
  }

  async function loadDay() {
    const date = dateInput.value;
    if (!/^\d{4}-\d{2}-\d{2}$/.test(date)) {
      setStatus("Elige una fecha válida.");
      return;
    }

    setLoading(true);
    setStatus("Cargando agenda...");

    try {
      const response = await fetch(`${apiBase}/reports/daily?date=${encodeURIComponent(date)}`);
      const data = await response.json().catch(() => ({}));
      if (!response.ok) {
        throw new Error(data.error || "No se pudo cargar la agenda.");
      }

      appointments = Array.isArray(data.appointments) ? data.appointments : [];
      syncBarberOptions(appointments);
      paint();
      setStatus(
        appointments.length
          ? `${appointments.length} cita${appointments.length === 1 ? "" : "s"} en ${date}.`
          : "Día sin citas registradas."
      );
    } catch (err) {
      appointments = [];
      summaryBox && (summaryBox.innerHTML = "");
      listBox.innerHTML = `
        <div class="alert alert-danger mb-0">
          ${err.message || "No se pudo cargar la agenda."}
        </div>
      `;
      setStatus("");
    } finally {
      setLoading(false);
    }
  }

  dateInput.value = todayInShopZone();
  form.addEventListener("submit", (event) => {
    event.preventDefault();
    loadDay();
  });
  dateInput.addEventListener("change", loadDay);
  barberSelect?.addEventListener("change", () => {
    paint();
    const rows = visibleAppointments();
    setStatus(
      barberSelect.value === "all"
        ? `${appointments.length} cita${appointments.length === 1 ? "" : "s"} en ${dateInput.value}.`
        : `${rows.length} cita${rows.length === 1 ? "" : "s"} con ${barberSelect.value}.`
    );
  });

  loadDay();
  return { reload: loadDay };
}
