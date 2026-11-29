import { createBookingLoadingController } from "./loadingIndicators.js";

export function resolveAssignedBarberName({
  assignedBarber,
  barberName,
  selectedBarberValue = "",
}) {
  const serverBarberName = String(assignedBarber?.name || "").trim();
  if (serverBarberName) {
    return serverBarberName;
  }

  const cleanLabel = String(barberName || "").trim();
  const isNoPreference =
    !selectedBarberValue ||
    selectedBarberValue === "any" ||
    /^sin preferencia/i.test(cleanLabel);

  if (isNoPreference) {
    return "Por asignar";
  }

  return cleanLabel.split("·")[0].trim() || cleanLabel;
}

export function buildAppointmentSummaryText({
  folio,
  customerName,
  phone,
  serviceName,
  assignedBarber,
  barberName,
  selectedBarberValue,
  priceText,
  formattedDate,
}) {
  const resolvedBarber = resolveAssignedBarberName({
    assignedBarber,
    barberName,
    selectedBarberValue,
  });

  const lines = [
    "Hola Catrin Men's Barbershop, comparto los datos de mi cita:",
    folio ? `• Folio: ${folio}` : null,
    customerName ? `• Nombre: ${customerName}` : null,
    phone ? `• Teléfono: ${phone}` : null,
    serviceName ? `• Servicio: ${serviceName}` : null,
    `• Barbero asignado: ${resolvedBarber}`,
    `• Fecha y hora: ${formattedDate}`,
    priceText ? `• Precio ref.: ${priceText}` : null,
    "• Política: Cancelar al menos 3 horas antes.",
  ].filter(Boolean);

  return lines.join("\n");
}

export function initCatrinBookingModule({
  apiBase = "/api",
  timeZone = "America/Hermosillo",
  locale = "es-MX",
  instagramHandle = "catrin_mens_barbershop",
  stepMinutes = 30,
} = {}) {
  const bookingForm = document.querySelector("#booking-form");
  const cancelForm = document.querySelector("#cancel-form");
  const bookingStatus = document.querySelector("#booking-status");
  const cancelStatus = document.querySelector("#cancel-status");
  const confirmationBox = document.querySelector("#appointment-confirmation");
  const summaryTextEl = document.querySelector("#appointment-summary-text");
  const copyBtn = document.querySelector("#btn-copy-summary");
  const igLink = document.querySelector("#btn-send-instagram");

  if (!bookingForm) return null;

  const serviceSelect = bookingForm.elements.serviceId;
  const barberSelect = bookingForm.elements.barberId;
  const dateInput = bookingForm.elements.date;
  const timeSelect = bookingForm.elements.time;

  const loaderUI = createBookingLoadingController();

  const todayLocal = new Date().toLocaleDateString("en-CA", { timeZone });
  if (dateInput) dateInput.min = todayLocal;

  const savedPhone = localStorage.getItem("catrin_last_phone");
  const savedFolio = localStorage.getItem("catrin_last_folio");
  if (savedPhone && bookingForm.elements.phone) {
    bookingForm.elements.phone.value = savedPhone;
  }
  if (savedPhone && cancelForm?.elements?.phone) {
    cancelForm.elements.phone.value = savedPhone;
  }
  if (savedFolio && cancelForm?.elements?.folio) {
    cancelForm.elements.folio.value = savedFolio;
  }

  function formatDateTime(isoString) {
    const d = new Date(isoString);
    if (!isoString || Number.isNaN(d.getTime())) return "Por confirmar";
    return d.toLocaleString(locale, {
      timeZone,
      dateStyle: "full",
      timeStyle: "short",
    });
  }

  function renderConfirmation(details) {
    const summaryText = buildAppointmentSummaryText({
      ...details,
      formattedDate: formatDateTime(details.startsAt),
    });

    if (summaryTextEl) summaryTextEl.textContent = summaryText;
    if (igLink) {
      igLink.href = `https://www.instagram.com/${instagramHandle}/`;
    }
    if (confirmationBox) confirmationBox.hidden = false;
  }

  copyBtn?.addEventListener("click", async () => {
    const text = summaryTextEl?.textContent || "";
    if (!text) return;
    try {
      await navigator.clipboard.writeText(text);
      copyBtn.textContent = "¡Copiado!";
      setTimeout(() => {
        copyBtn.textContent = "Copiar comprobante";
      }, 2000);
    } catch {
      copyBtn.textContent = "Selecciona y copia el texto";
    }
  });

  async function loadCatalog() {
    try {
      const res = await fetch(`${apiBase}/catalog`);
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || "Error cargando catálogo.");

      serviceSelect.innerHTML = `<option value="">Selecciona un servicio</option>`;
      for (const s of data.services || []) {
        const opt = document.createElement("option");
        opt.value = s.id;
        opt.textContent = `${s.name} · $${s.price_amount} (${s.duration_minutes} min)`;
        serviceSelect.appendChild(opt);
      }

      barberSelect.innerHTML = `<option value="any">Sin preferencia (asignación automática)</option>`;
      for (const b of data.barbers || []) {
        const opt = document.createElement("option");
        opt.value = b.id;
        opt.textContent = b.specialty ? `${b.name} · ${b.specialty}` : b.name;
        barberSelect.appendChild(opt);
      }
    } catch (err) {
      if (bookingStatus) bookingStatus.textContent = err.message;
    }
  }

  async function refreshAvailability() {
    const serviceId = serviceSelect?.value || "";
    const barberId = barberSelect?.value || "any";
    const date = dateInput?.value || "";

    if (!serviceId || !date) {
      timeSelect.innerHTML = `<option value="">Elige servicio, barbero y fecha</option>`;
      timeSelect.disabled = true;
      return;
    }

    timeSelect.disabled = true;
    loaderUI.setAvailabilityLoading(true, "Consultando horarios disponibles...");

    try {
      const params = new URLSearchParams({
        serviceId,
        barberId,
        date,
        stepMinutes: String(stepMinutes),
      });
      const res = await fetch(`${apiBase}/availability?${params.toString()}`);
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || "Error al consultar horarios.");

      if (!data.slots?.length) {
        timeSelect.innerHTML = `<option value="">Sin horarios disponibles este día</option>`;
        return;
      }

      timeSelect.innerHTML = `<option value="">Selecciona un horario</option>`;
      for (const slot of data.slots) {
        const opt = document.createElement("option");
        opt.value = slot.time;
        opt.dataset.startsAt = slot.startsAt;
        opt.textContent = slot.time;
        timeSelect.appendChild(opt);
      }
      timeSelect.disabled = false;
    } catch (err) {
      timeSelect.innerHTML = `<option value="">${err.message}</option>`;
    } finally {
      loaderUI.setAvailabilityLoading(false);
    }
  }

  serviceSelect?.addEventListener("change", refreshAvailability);
  barberSelect?.addEventListener("change", refreshAvailability);
  dateInput?.addEventListener("change", refreshAvailability);

  bookingForm.addEventListener("submit", async (event) => {
    event.preventDefault();

    const selectedTimeOpt = timeSelect?.selectedOptions?.[0];
    const payload = {
      fullName: bookingForm.elements.fullName.value.trim(),
      phone: bookingForm.elements.phone.value.trim(),
      serviceId: serviceSelect.value,
      barberId: barberSelect.value || "any",
      startsAt: selectedTimeOpt?.dataset?.startsAt || "",
    };

    if (!payload.fullName || !payload.phone || !payload.serviceId || !payload.startsAt) {
      if (bookingStatus) {
        bookingStatus.textContent = "Completa nombre, teléfono, servicio, fecha y horario.";
      }
      return;
    }

    const serviceLabel = serviceSelect.selectedOptions[0]?.textContent || "";
    const barberLabel = barberSelect.selectedOptions[0]?.textContent || "";

    loaderUI.setSubmitting(true, "Confirmando cita...");
    if (bookingStatus) bookingStatus.textContent = "Guardando tu reserva...";

    try {
      const res = await fetch(`${apiBase}/appointments`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
      });
      const result = await res.json();
      if (!res.ok) throw new Error(result.error || "No se pudo confirmar la cita.");

      const folio = result.appointment?.folio || "";
      const startsAt = result.appointment?.starts_at || payload.startsAt;
      const priceText = result.pricing?.amount
        ? `$${result.pricing.amount} ${result.pricing.currency || ""}`.trim()
        : "";

      const assignedBarberName = resolveAssignedBarberName({
        assignedBarber: result.assignedBarber,
        barberName: barberLabel,
        selectedBarberValue: payload.barberId,
      });

      localStorage.setItem("catrin_last_folio", folio);
      localStorage.setItem("catrin_last_phone", payload.phone);

      if (cancelForm?.elements?.folio) cancelForm.elements.folio.value = folio;
      if (cancelForm?.elements?.phone) cancelForm.elements.phone.value = payload.phone;

      if (bookingStatus) {
        bookingStatus.textContent =
          `Cita confirmada con ${assignedBarberName} — Folio: ${folio}. ` +
          `${result.cancellationPolicy || "Cancela al menos 3 horas antes."}`;
      }

      renderConfirmation({
        folio,
        customerName: payload.fullName || result.customer?.full_name || "",
        phone: payload.phone,
        serviceName: serviceLabel,
        assignedBarber: result.assignedBarber,
        barberName: barberLabel,
        selectedBarberValue: payload.barberId,
        startsAt,
        priceText,
      });

      await refreshAvailability();
    } catch (err) {
      if (bookingStatus) bookingStatus.textContent = err.message;
    } finally {
      loaderUI.setSubmitting(false);
    }
  });

  cancelForm?.addEventListener("submit", async (event) => {
    event.preventDefault();

    const folio = cancelForm.elements.folio.value.trim().toUpperCase();
    const phone = cancelForm.elements.phone.value.trim();
    const reason = cancelForm.elements.reason?.value?.trim() || "";

    if (!folio || !phone) {
      if (cancelStatus) cancelStatus.textContent = "Ingresa folio y teléfono.";
      return;
    }

    const cancelBtn = cancelForm.querySelector('button[type="submit"]');
    if (cancelBtn) cancelBtn.disabled = true;
    if (cancelStatus) cancelStatus.textContent = "Cancelando cita...";

    try {
      const res = await fetch(
        `${apiBase}/appointments/${encodeURIComponent(folio)}/cancel`,
        {
          method: "PATCH",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify({ phone, reason }),
        }
      );
      const data = await res.json();
      if (!res.ok) throw new Error(data.error || "No se pudo cancelar la cita.");

      if (cancelStatus) cancelStatus.textContent = data.message;
      await refreshAvailability();
    } catch (err) {
      if (cancelStatus) cancelStatus.textContent = err.message;
    } finally {
      if (cancelBtn) cancelBtn.disabled = false;
    }
  });

  loadCatalog();

  return { refreshAvailability };
}
