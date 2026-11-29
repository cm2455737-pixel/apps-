export function bindCancelToActiveLookup({
  apiBase = "/api",
  cancelFormSelector = "#cancel-form",
  activeLookupController,
  reschedulePanelSelector = "#reschedule-panel",
  onAfterCancel,
} = {}) {
  const cancelForm = document.querySelector(cancelFormSelector);
  const reschedulePanel = document.querySelector(reschedulePanelSelector);

  if (!cancelForm || !activeLookupController) return null;

  cancelForm.addEventListener(
    "submit",
    async () => {
      const formData = new FormData(cancelForm);
      const rawFolio = String(formData.get("folio") || "").trim().toUpperCase();
      const rawPhone = String(formData.get("phone") || "").trim();

      if (!rawFolio || !rawPhone) return;

      // Esperar brevemente a que el handler de cancelación complete el PATCH
      setTimeout(async () => {
        const activeReschedFolio = String(
          reschedulePanel?.querySelector('[name="folio"]')?.value || ""
        )
          .trim()
          .toUpperCase();

        if (reschedulePanel && activeReschedFolio === rawFolio) {
          reschedulePanel.hidden = true;
        }

        await activeLookupController.refreshActiveAppointments({ silentIfEmpty: true });

        if (typeof onAfterCancel === "function") {
          await onAfterCancel({ folio: rawFolio, phone: rawPhone });
        }
      }, 600);
    },
    true
  );

  return {
    refresh: () => activeLookupController.refreshActiveAppointments({ silentIfEmpty: true }),
  };
}
