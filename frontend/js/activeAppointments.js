export function initActiveAppointmentsLookup({
  apiBase = "/api",
  timeZone = "America/Hermosillo",
  locale = "es-MX",
  selectors = {
    lookupForm: "#active-lookup-form",
    phoneInput: '[name="phone"]',
    customerNameInput: "#booking-name",
    resultBox: "#active-appointments-list",
    statusText: "#active-lookup-status",
    cancelForm: "#cancel-form",
  },
} = {}) {
  const lookupForm = document.querySelector(selectors.lookupForm);
  const resultBox = document.querySelector(selectors.resultBox);
  const statusText = document.querySelector(selectors.statusText);
  const cancelForm = document.querySelector(selectors.cancelForm);
  const customerNameInput = document.querySelector(selectors.customerNameInput);

  if (!lookupForm || !resultBox) return null;

  const phoneInput = lookupForm.querySelector(selectors.phoneInput);
  const submitBtn = lookupForm.querySelector('button[type="submit"]');

  const savedPhone = localStorage.getItem("catrin_last_phone");
  if (savedPhone && phoneInput && !phoneInput.value) {
    phoneInput.value = savedPhone;
  }

  function formatDateTime(isoString) {
    const d = new Date(isoString);
    if (!isoString || Number.isNaN(d.getTime())) return "Por confirmar";
    return d.toLocaleString(locale, {
      timeZone,
      dateStyle: "medium",
      timeStyle: "short",
    });
  }

  function renderAppointments(appointments = []) {
    resultBox.innerHTML = "";

    if (!appointments.length) {
      resultBox.innerHTML = `
        <div class="alert alert-secondary mb-0">
          No tienes citas activas próximas con este número.
        </div>
      `;
      return;
    }

    for (const appt of appointments) {
      const card = document.createElement("div");
      card.className = "card border rounded-3 mb-3";

      const feeNote = appt.can_cancel_free
        ? "Cancelación o reprogramación sin cargo disponible (más de 3 horas de anticipación)."
        : "A menos de 3 horas del inicio; aplica política de 3 horas (cargo / no-show).";

      card.innerHTML = `
        <div class="card-body p-3">
          <div class="d-flex flex-wrap justify-content-between align-items-start gap-2 mb-2">
            <div>
              <span class="badge btn-catrin-gold me-2">${appt.folio}</span>
              <strong class="text-body">${appt.service_name}</strong>
            </div>
            <span class="small fw-semibold">
              $${appt.price_amount} ${appt.currency || ""} · ${appt.duration_minutes} min
            </span>
          </div>
          <div class="small text-body-secondary mb-1">
            Barbero: <strong class="text-body">${appt.barber_name}</strong> ·
            Fecha y hora: <strong class="text-body">${formatDateTime(appt.starts_at)}</strong>
          </div>
          <div class="small text-body-secondary mb-3">${feeNote}</div>
          <div class="d-flex flex-wrap gap-2">
            <button
              type="button"
              class="btn btn-outline-danger btn-sm js-select-cancel"
              data-folio="${appt.folio}"
              data-phone="${appt.phone_e164}"
              data-service-id="${appt.service_id}"
              data-barber-id="${appt.barber_id}"
              data-can-cancel-free="${appt.can_cancel_free}"
            >
              Seleccionar para cancelar
            </button>
          </div>
        </div>
      `;

      resultBox.appendChild(card);
    }
  }

  resultBox.addEventListener("click", (event) => {
    const btn = event.target.closest(".js-select-cancel");
    if (!btn || !cancelForm) return;

    const folio = btn.dataset.folio || "";
    const phone = btn.dataset.phone || "";

    if (cancelForm.elements?.folio) cancelForm.elements.folio.value = folio;
    if (cancelForm.elements?.phone) cancelForm.elements.phone.value = phone;

    cancelForm.scrollIntoView({ behavior: "smooth", block: "nearest" });
  });

  async function lookupByPhone(rawPhone) {
    const phone = String(rawPhone || "").trim();
    if (!phone) {
      if (statusText) statusText.textContent = "Ingresa tu número de teléfono.";
      return;
    }

    if (submitBtn) submitBtn.disabled = true;
    if (statusText) statusText.textContent = "Buscando citas activas...";

    try {
      const params = new URLSearchParams({ phone });
      const res = await fetch(`${apiBase}/appointments/active?${params.toString()}`);
      const data = await res.json().catch(() => ({}));

      if (!res.ok) {
        throw new Error(data.error || "No se pudieron consultar las citas.");
      }

      localStorage.setItem("catrin_last_phone", data.phone || phone);

      if (data.customerName && customerNameInput && !customerNameInput.value) {
        customerNameInput.value = data.customerName;
      }

      renderAppointments(data.appointments || []);
      if (statusText) {
        statusText.textContent = data.appointments?.length
          ? `Se encontraron ${data.appointments.length} cita(s) activa(s).`
          : "";
      }
    } catch (err) {
      if (statusText) statusText.textContent = err.message;
      resultBox.innerHTML = "";
    } finally {
      if (submitBtn) submitBtn.disabled = false;
    }
  }

  function getCurrentLookupPhone() {
    const fromLookup = String(phoneInput?.value || "").trim();
    if (fromLookup) return fromLookup;

    const fromCancel = String(cancelForm?.elements?.phone?.value || "").trim();
    if (fromCancel) return fromCancel;

    return String(localStorage.getItem("catrin_last_phone") || "").trim();
  }

  async function refreshActiveAppointments({ silentIfEmpty = true } = {}) {
    const targetPhone = getCurrentLookupPhone();
    if (!targetPhone) {
      if (!silentIfEmpty && statusText) {
        statusText.textContent = "Ingresa un número de teléfono para consultar citas.";
      }
      return null;
    }

    if (phoneInput && !phoneInput.value) {
      phoneInput.value = targetPhone;
    }

    return lookupByPhone(targetPhone);
  }

  lookupForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    const formData = new FormData(lookupForm);
    await lookupByPhone(formData.get("phone"));
  });

  return {
    lookupByPhone,
    refreshActiveAppointments,
  };
}
