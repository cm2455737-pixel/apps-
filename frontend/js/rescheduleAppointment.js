export function initRescheduleFlow({
  apiBase = "/api",
  timeZone = "America/Hermosillo",
  locale = "es-MX",
  stepMinutes = 30,
  onRescheduled,
} = {}) {
  const listContainer = document.querySelector("#active-appointments-list");
  const panel = document.querySelector("#reschedule-panel");
  const form = document.querySelector("#reschedule-form");
  const badge = document.querySelector("#reschedule-folio-badge");
  const statusEl = document.querySelector("#reschedule-status");
  const closeBtn = document.querySelector("#btn-cancel-reschedule");

  if (!listContainer || !panel || !form) return null;

  const dateInput = form.elements.newDate;
  const timeSelect = form.elements.newTime;
  const submitBtn = form.querySelector('button[type="submit"]');

  const todayLocal = new Date().toLocaleDateString("en-CA", { timeZone });
  if (dateInput) dateInput.min = todayLocal;

  function enhanceAppointmentCards() {
    const cancelBtns = listContainer.querySelectorAll(".js-select-cancel");
    cancelBtns.forEach((cancelBtn) => {
      const parent = cancelBtn.parentElement;
      if (!parent || parent.querySelector(".js-select-reschedule")) return;

      const reschedBtn = document.createElement("button");
      reschedBtn.type = "button";
      reschedBtn.className = "btn btn-catrin-outline btn-sm js-select-reschedule";
      reschedBtn.textContent = "Reprogramar";
      reschedBtn.dataset.folio = cancelBtn.dataset.folio || "";
      reschedBtn.dataset.phone = cancelBtn.dataset.phone || "";
      reschedBtn.dataset.serviceId = cancelBtn.dataset.serviceId || "";
      reschedBtn.dataset.barberId = cancelBtn.dataset.barberId || "";
      reschedBtn.dataset.canReschedule = cancelBtn.dataset.canCancelFree || "true";

      parent.insertBefore(reschedBtn, cancelBtn);
    });
  }

  const observer = new MutationObserver(enhanceAppointmentCards);
  observer.observe(listContainer, { childList: true, subtree: true });
  enhanceAppointmentCards();

  async function loadNewSlots() {
    const serviceId = form.elements.serviceId.value;
    const barberId = form.elements.barberId.value;
    const date = dateInput?.value || "";

    if (!serviceId || !date) {
      timeSelect.innerHTML = `<option value="">Elige una fecha</option>`;
      timeSelect.disabled = true;
      return;
    }

    timeSelect.innerHTML = `<option value="">Cargando horarios...</option>`;
    timeSelect.disabled = true;

    try {
      const params = new URLSearchParams({
        serviceId,
        barberId,
        date,
        stepMinutes: String(stepMinutes),
      });
      const res = await fetch(`${apiBase}/availability?${params.toString()}`);
      const data = await res.json().catch(() => ({}));

      if (!res.ok) {
        throw new Error(data.error || "Error al consultar horarios.");
      }

      const minValidTimeMs = Date.now() + 3 * 60 * 60 * 1000;
      const validSlots = (data.slots || []).filter(
        (s) => new Date(s.startsAt).getTime() >= minValidTimeMs
      );

      if (!validSlots.length) {
        timeSelect.innerHTML = `<option value="">Sin horarios con 3h de anticipación</option>`;
        return;
      }

      timeSelect.innerHTML = `<option value="">Elige nuevo horario</option>`;
      for (const slot of validSlots) {
        const opt = document.createElement("option");
        opt.value = slot.time;
        opt.dataset.startsAt = slot.startsAt;
        opt.textContent = slot.time;
        timeSelect.appendChild(opt);
      }
      timeSelect.disabled = false;
    } catch (err) {
      timeSelect.innerHTML = `<option value="">${err.message}</option>`;
    }
  }

  listContainer.addEventListener("click", (event) => {
    const btn = event.target.closest(".js-select-reschedule");
    if (!btn) return;

    const folio = btn.dataset.folio || "";
    const phone = btn.dataset.phone || "";
    const serviceId = btn.dataset.serviceId || "";
    const barberId = btn.dataset.barberId || "";

    form.elements.folio.value = folio;
    form.elements.phone.value = phone;
    form.elements.serviceId.value = serviceId;
    form.elements.barberId.value = barberId;
    if (dateInput) dateInput.value = "";
    if (timeSelect) {
      timeSelect.innerHTML = `<option value="">Elige una fecha</option>`;
      timeSelect.disabled = true;
    }

    if (badge) badge.textContent = folio;
    if (statusEl) {
      statusEl.textContent =
        btn.dataset.canReschedule === "false"
          ? "Aviso: faltan menos de 3 horas para tu cita actual; el servidor validará la regla."
          : "";
    }

    panel.hidden = false;
    panel.scrollIntoView({ behavior: "smooth", block: "nearest" });
  });

  closeBtn?.addEventListener("click", () => {
    panel.hidden = true;
    if (statusEl) statusEl.textContent = "";
  });

  dateInput?.addEventListener("change", loadNewSlots);

  form.addEventListener("submit", async (event) => {
    event.preventDefault();

    const folio = form.elements.folio.value.trim().toUpperCase();
    const phone = form.elements.phone.value.trim();
    const barberId = form.elements.barberId.value.trim();
    const date = dateInput?.value || "";
    const time = timeSelect?.value || "";
    const slotStartsAt = timeSelect?.selectedOptions?.[0]?.dataset?.startsAt;

    if (!folio || !phone || !date || !time) {
      if (statusEl) statusEl.textContent = "Completa la nueva fecha y el nuevo horario.";
      return;
    }

    const newStartsAt = slotStartsAt || new Date(`${date}T${time}:00`).toISOString();

    if (submitBtn) submitBtn.disabled = true;
    if (statusEl) statusEl.textContent = "Reprogramando cita...";

    try {
      const res = await fetch(
        `${apiBase}/appointments/${encodeURIComponent(folio)}/reschedule`,
        {
          method: "PATCH",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ phone, newStartsAt, barberId }),
        }
      );
      const data = await res.json().catch(() => ({}));

      if (!res.ok) {
        throw new Error(data.error || "No se pudo reprogramar la cita.");
      }

      const formatted = new Date(data.appointment.starts_at).toLocaleString(locale, {
        timeZone,
        dateStyle: "medium",
        timeStyle: "short",
      });

      if (statusEl) {
        statusEl.textContent = `Cita ${folio} reprogramada para ${formatted}.`;
      }

      if (typeof onRescheduled === "function") {
        await onRescheduled(data);
      }

      await loadNewSlots();
    } catch (err) {
      if (statusEl) statusEl.textContent = err.message;
      await loadNewSlots();
    } finally {
      if (submitBtn) submitBtn.disabled = false;
    }
  });

  return { loadNewSlots };
}
