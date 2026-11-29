export function createBookingLoadingController({
  bookingFormSelector = "#booking-form",
  availabilityLoaderSelector = "#availability-loader",
} = {}) {
  const form = document.querySelector(bookingFormSelector);
  const availabilityLoader = document.querySelector(availabilityLoaderSelector);
  const submitBtn = form?.querySelector('button[type="submit"]');
  const submitSpinner = submitBtn?.querySelector(".spinner-border");
  const submitLabel = submitBtn?.querySelector(".btn-label");
  const defaultSubmitText = submitLabel?.textContent?.trim() || "Confirmar cita";

  function setAvailabilityLoading(isLoading, message = "Consultando horarios disponibles...") {
    if (!availabilityLoader) return;

    const textNode = availabilityLoader.lastElementChild;
    if (textNode && message) {
      textNode.textContent = message;
    }

    if (isLoading) {
      availabilityLoader.classList.remove("d-none");
      availabilityLoader.classList.add("d-flex");
    } else {
      availabilityLoader.classList.remove("d-flex");
      availabilityLoader.classList.add("d-none");
    }
  }

  function setSubmitting(isSubmitting, loadingText = "Confirmando cita...") {
    if (!submitBtn) return;

    submitBtn.disabled = Boolean(isSubmitting);

    if (submitSpinner) {
      submitSpinner.classList.toggle("d-none", !isSubmitting);
    }

    if (submitLabel) {
      submitLabel.textContent = isSubmitting ? loadingText : defaultSubmitText;
    }
  }

  return {
    setAvailabilityLoading,
    setSubmitting,
  };
}
