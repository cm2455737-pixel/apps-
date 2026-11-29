import express from "express";
import { Pool } from "pg";
import {
  normalizePhoneE164,
  parseTimeToMinutes,
  minutesToHHMM,
  localDateAndMinutesToUTCDate,
  toLocalParts,
  generateFolio,
} from "../utils/time.js";

const router = express.Router();
const pool = new Pool({ connectionString: process.env.DATABASE_URL });
const SHOP_TZ = process.env.SHOP_TIMEZONE || "America/Hermosillo";

// GET /api/catalog
router.get("/catalog", async (_req, res) => {
  try {
    const [servicesRes, barbersRes] = await Promise.all([
      pool.query(
        `SELECT id, name, duration_minutes, price_amount, currency
         FROM services
         WHERE is_active = TRUE
         ORDER BY price_amount ASC, name ASC`
      ),
      pool.query(
        `SELECT id, name, specialty
         FROM barbers
         WHERE is_active = TRUE
         ORDER BY name ASC`
      ),
    ]);

    return res.json({
      timezone: SHOP_TZ,
      services: servicesRes.rows,
      barbers: barbersRes.rows,
    });
  } catch (err) {
    console.error("Error loading catalog:", err);
    return res.status(500).json({ error: "No se pudo cargar el catálogo." });
  }
});

// GET /api/availability?serviceId=...&date=YYYY-MM-DD&stepMinutes=30&barberId=...
router.get("/availability", async (req, res) => {
  const { serviceId, date } = req.query;
  const rawBarberId = String(req.query.barberId || "").trim();
  const anyBarber = !rawBarberId || rawBarberId === "any";
  const stepMinutes = Number(req.query.stepMinutes) || 30;

  if (!serviceId || !/^\d{4}-\d{2}-\d{2}$/.test(String(date || ""))) {
    return res.status(400).json({
      error: "Parámetros requeridos: serviceId y date (YYYY-MM-DD).",
    });
  }

  if (![15, 20, 30, 60].includes(stepMinutes)) {
    return res.status(400).json({
      error: "stepMinutes debe ser 15, 20, 30 o 60.",
    });
  }

  try {
    const svcRes = await pool.query(
      `SELECT id, duration_minutes FROM services WHERE id = $1 AND is_active = TRUE`,
      [serviceId]
    );
    const service = svcRes.rows[0];
    if (!service) {
      return res.status(404).json({ error: "Servicio no encontrado." });
    }

    const barbersRes = await pool.query(
      `
      SELECT
        b.id,
        b.name,
        bwh.start_time,
        bwh.end_time
      FROM barbers b
      JOIN barber_working_hours bwh
        ON bwh.barber_id = b.id
       AND bwh.day_of_week = EXTRACT(DOW FROM ($1::DATE))::SMALLINT
      WHERE b.is_active = TRUE
        AND ($2::TEXT = '' OR $2::TEXT = 'any' OR b.id::TEXT = $2::TEXT)
      ORDER BY b.name ASC
      `,
      [date, rawBarberId]
    );

    if (barbersRes.rows.length === 0) {
      return res.json({
        date,
        anyBarber,
        durationMinutes: service.duration_minutes,
        slots: [],
      });
    }

    const dayStartUtc = localDateAndMinutesToUTCDate(date, 0, SHOP_TZ);
    const nextDayStartUtc = localDateAndMinutesToUTCDate(date, 24 * 60, SHOP_TZ);
    const barberIds = barbersRes.rows.map((b) => b.id);

    const bookedRes = await pool.query(
      `
      SELECT barber_id, starts_at, ends_at
      FROM appointments
      WHERE barber_id = ANY($1::UUID[])
        AND status IN ('pending_confirmation', 'confirmed')
        AND starts_at < $3
        AND ends_at > $2
      `,
      [barberIds, dayStartUtc.toISOString(), nextDayStartUtc.toISOString()]
    );

    const bookedByBarber = new Map();
    for (const r of bookedRes.rows) {
      const list = bookedByBarber.get(r.barber_id) || [];
      list.push({
        startMs: new Date(r.starts_at).getTime(),
        endMs: new Date(r.ends_at).getTime(),
      });
      bookedByBarber.set(r.barber_id, list);
    }

    const minStartMin = Math.min(
      ...barbersRes.rows.map((b) => parseTimeToMinutes(b.start_time))
    );
    const maxEndMin = Math.max(
      ...barbersRes.rows.map((b) => parseTimeToMinutes(b.end_time))
    );

    const durationMin = Number(service.duration_minutes);
    const nowMs = Date.now();
    const slots = [];

    for (
      let startMin = minStartMin;
      startMin + durationMin <= maxEndMin;
      startMin += stepMinutes
    ) {
      const slotStartDate = localDateAndMinutesToUTCDate(date, startMin, SHOP_TZ);
      const slotEndDate = localDateAndMinutesToUTCDate(
        date,
        startMin + durationMin,
        SHOP_TZ
      );
      const slotStartMs = slotStartDate.getTime();
      const slotEndMs = slotEndDate.getTime();

      if (slotStartMs <= nowMs) continue;

      const availableBarbers = barbersRes.rows.filter((b) => {
        const bStart = parseTimeToMinutes(b.start_time);
        const bEnd = parseTimeToMinutes(b.end_time);
        if (startMin < bStart || startMin + durationMin > bEnd) return false;

        const ranges = bookedByBarber.get(b.id) || [];
        return !ranges.some(
          (r) => slotStartMs < r.endMs && slotEndMs > r.startMs
        );
      });

      if (availableBarbers.length > 0) {
        slots.push({
          time: minutesToHHMM(startMin),
          startsAt: slotStartDate.toISOString(),
          endsAt: slotEndDate.toISOString(),
          availableBarberIds: availableBarbers.map((b) => b.id),
        });
      }
    }

    return res.json({
      date,
      timezone: SHOP_TZ,
      anyBarber,
      durationMinutes: durationMin,
      stepMinutes,
      slots,
    });
  } catch (err) {
    console.error("Error fetching availability:", err);
    return res.status(500).json({ error: "Error al calcular disponibilidad." });
  }
});

async function pickAvailableBarber({ client, startDate, endDate, requestedBarberId }) {
  const cleanBarberId = String(requestedBarberId || "").trim();
  const anyBarber = !cleanBarberId || cleanBarberId === "any";

  const localStart = toLocalParts(startDate, SHOP_TZ);
  const localEnd = toLocalParts(endDate, SHOP_TZ);
  if (localStart.dateStr !== localEnd.dateStr) {
    return { error: "El servicio excede la jornada del día.", status: 400 };
  }

  const dayStartUtc = localDateAndMinutesToUTCDate(localStart.dateStr, 0, SHOP_TZ);
  const nextDayStartUtc = localDateAndMinutesToUTCDate(
    localStart.dateStr,
    24 * 60,
    SHOP_TZ
  );

  const candidatesRes = await client.query(
    `
    SELECT
      b.id,
      b.name,
      bwh.start_time,
      bwh.end_time,
      COUNT(a.id)::INT AS day_appointments_count
    FROM barbers b
    JOIN barber_working_hours bwh
      ON bwh.barber_id = b.id
     AND bwh.day_of_week = EXTRACT(DOW FROM ($1::TIMESTAMPTZ AT TIME ZONE $2))::SMALLINT
    LEFT JOIN appointments a
      ON a.barber_id = b.id
     AND a.status IN ('pending_confirmation', 'confirmed')
     AND a.starts_at < $4
     AND a.ends_at > $3
    WHERE b.is_active = TRUE
      AND ($5::BOOLEAN OR b.id::TEXT = $6::TEXT)
    GROUP BY b.id, b.name, bwh.start_time, bwh.end_time
    ORDER BY day_appointments_count ASC, b.name ASC
    `,
    [
      startDate.toISOString(),
      SHOP_TZ,
      dayStartUtc.toISOString(),
      nextDayStartUtc.toISOString(),
      anyBarber,
      cleanBarberId,
    ]
  );

  for (const cand of candidatesRes.rows) {
    const workStart = cand.start_time.slice(0, 5);
    const workEnd = cand.end_time.slice(0, 5);
    if (localStart.hhmm < workStart || localEnd.hhmm > workEnd) {
      continue;
    }

    const conflictRes = await client.query(
      `
      SELECT 1
      FROM appointments
      WHERE barber_id = $1
        AND status IN ('pending_confirmation', 'confirmed')
        AND tstzrange(starts_at, ends_at, '[)') && tstzrange($2::TIMESTAMPTZ, $3::TIMESTAMPTZ, '[)')
      LIMIT 1
      `,
      [cand.id, startDate.toISOString(), endDate.toISOString()]
    );

    if (conflictRes.rowCount === 0) {
      return { barber: cand, anyBarber };
    }
  }

  return {
    error: anyBarber
      ? "No hay barberos disponibles en ese horario."
      : "Ese horario ya está ocupado con el barbero seleccionado.",
    status: 409,
  };
}

// POST /api/appointments
router.post("/appointments", async (req, res) => {
  const { fullName, phone, serviceId, barberId, startsAt } = req.body || {};
  const cleanName = String(fullName || "").trim();
  const phoneE164 = normalizePhoneE164(phone || "");
  const startDate = new Date(startsAt);

  if (!cleanName || !phoneE164 || !serviceId || Number.isNaN(startDate.getTime())) {
    return res.status(400).json({
      error: "Nombre, teléfono, servicio y fecha/hora son obligatorios.",
    });
  }

  if (startDate.getTime() <= Date.now()) {
    return res.status(400).json({ error: "La cita debe programarse en el futuro." });
  }

  const client = await pool.connect();
  try {
    const svcRes = await client.query(
      `SELECT id, name, duration_minutes, price_amount, currency
       FROM services
       WHERE id = $1 AND is_active = TRUE`,
      [serviceId]
    );
    const service = svcRes.rows[0];
    if (!service) {
      return res.status(404).json({ error: "Servicio no disponible." });
    }

    const endDate = new Date(
      startDate.getTime() + Number(service.duration_minutes) * 60 * 1000
    );

    for (let attempt = 0; attempt < 3; attempt++) {
      try {
        await client.query("BEGIN");

        const customerRes = await client.query(
          `
          INSERT INTO customers (full_name, phone_e164)
          VALUES ($1, $2)
          ON CONFLICT (phone_e164)
          DO UPDATE SET full_name = EXCLUDED.full_name, updated_at = NOW()
          RETURNING id, full_name, phone_e164
          `,
          [cleanName, phoneE164]
        );
        const customer = customerRes.rows[0];

        const activeCountRes = await client.query(
          `
          SELECT COUNT(*)::INT AS cnt
          FROM appointments
          WHERE customer_id = $1
            AND status IN ('pending_confirmation', 'confirmed')
            AND starts_at > NOW()
          `,
          [customer.id]
        );
        if (activeCountRes.rows[0].cnt >= 3) {
          await client.query("ROLLBACK");
          return res.status(409).json({
            error: "Ya tienes 3 citas activas próximas con este número.",
          });
        }

        const picked = await pickAvailableBarber({
          client,
          startDate,
          endDate,
          requestedBarberId: barberId,
        });

        if (picked.error) {
          await client.query("ROLLBACK");
          return res.status(picked.status || 409).json({ error: picked.error });
        }

        const folio = generateFolio(startDate);
        const insertRes = await client.query(
          `
          INSERT INTO appointments (
            folio, customer_id, barber_id, service_id, starts_at, ends_at, status
          )
          VALUES ($1, $2, $3, $4, $5, $6, 'confirmed')
          RETURNING id, folio, barber_id, service_id, starts_at, ends_at, status
          `,
          [
            folio,
            customer.id,
            picked.barber.id,
            service.id,
            startDate.toISOString(),
            endDate.toISOString(),
          ]
        );

        await client.query("COMMIT");

        return res.status(201).json({
          appointment: insertRes.rows[0],
          customer,
          assignedBarber: { id: picked.barber.id, name: picked.barber.name },
          pricing: { amount: service.price_amount, currency: service.currency },
          cancellationPolicy: "Cancela o reprograma al menos 3 horas antes para evitar cargo.",
        });
      } catch (innerErr) {
        await client.query("ROLLBACK");
        if (innerErr.code === "23P01") {
          const isAny = !barberId || String(barberId).trim() === "any";
          if (isAny && attempt < 2) continue;
          return res.status(409).json({
            error: "Ese horario acaba de ser reservado. Por favor elige otro.",
          });
        }
        throw innerErr;
      }
    }
  } catch (err) {
    console.error("Error creating appointment:", err);
    return res.status(500).json({ error: "No se pudo confirmar la cita." });
  } finally {
    client.release();
  }
});

// GET /api/appointments/active?phone=+526381234567
router.get("/appointments/active", async (req, res) => {
  const phoneE164 = normalizePhoneE164(req.query.phone || "");
  if (!phoneE164) {
    return res.status(400).json({ error: "Ingresa un número de teléfono válido." });
  }

  try {
    const result = await pool.query(
      `
      SELECT
        a.folio,
        a.status,
        a.starts_at,
        a.ends_at,
        c.full_name AS customer_name,
        c.phone_e164,
        b.id AS barber_id,
        b.name AS barber_name,
        s.id AS service_id,
        s.name AS service_name,
        s.duration_minutes,
        s.price_amount,
        s.currency,
        (a.starts_at - NOW()) >= INTERVAL '3 hours' AS can_cancel_free
      FROM appointments a
      JOIN customers c ON c.id = a.customer_id
      JOIN barbers b ON b.id = a.barber_id
      JOIN services s ON s.id = a.service_id
      WHERE c.phone_e164 = $1
        AND a.status IN ('pending_confirmation', 'confirmed')
        AND a.starts_at > NOW()
      ORDER BY a.starts_at ASC
      `,
      [phoneE164]
    );

    return res.json({
      phone: phoneE164,
      customerName: result.rows[0]?.customer_name || null,
      appointments: result.rows,
    });
  } catch (err) {
    console.error("Error fetching active appointments:", err);
    return res.status(500).json({ error: "No se pudieron consultar las citas activas." });
  }
});

// PATCH /api/appointments/:folio/cancel
router.patch("/appointments/:folio/cancel", async (req, res) => {
  const { folio } = req.params;
  const { phone, reason } = req.body || {};
  const phoneE164 = normalizePhoneE164(phone || "");

  if (!folio || !phoneE164) {
    return res.status(400).json({ error: "Folio y teléfono son obligatorios." });
  }

  try {
    const result = await pool.query(
      `
      UPDATE appointments a
      SET
        status = 'cancelled',
        cancelled_at = NOW(),
        cancellation_reason = COALESCE(NULLIF(TRIM($3), ''), 'Cancelado por el cliente'),
        late_cancellation_fee_applied = ((a.starts_at - NOW()) < INTERVAL '3 hours'),
        updated_at = NOW()
      FROM customers c
      WHERE a.customer_id = c.id
        AND a.folio = $1
        AND c.phone_e164 = $2
        AND a.status IN ('pending_confirmation', 'confirmed')
      RETURNING
        a.folio,
        a.status,
        a.cancelled_at,
        a.late_cancellation_fee_applied
      `,
      [String(folio).trim().toUpperCase(), phoneE164, reason || ""]
    );

    const cancelled = result.rows[0];
    if (!cancelled) {
      return res.status(404).json({
        error: "No se encontró una cita activa con ese folio y teléfono.",
      });
    }

    return res.json({
      message: cancelled.late_cancellation_fee_applied
        ? "Cita cancelada con menos de 3 horas de anticipación: aplica política de cargo / no-show."
        : "Cita cancelada sin cargo (más de 3 horas de anticipación).",
      appointment: cancelled,
    });
  } catch (err) {
    console.error("Error cancelling appointment:", err);
    return res.status(500).json({ error: "No se pudo cancelar la cita." });
  }
});

// PATCH /api/appointments/:folio/reschedule
router.patch("/appointments/:folio/reschedule", async (req, res) => {
  const { folio } = req.params;
  const { phone, newStartsAt, barberId } = req.body || {};

  const phoneE164 = normalizePhoneE164(phone || "");
  const newStartDate = new Date(newStartsAt);

  if (!folio || !phoneE164 || Number.isNaN(newStartDate.getTime())) {
    return res.status(400).json({
      error: "Folio, teléfono y nueva fecha/hora (newStartsAt) son obligatorios.",
    });
  }

  const client = await pool.connect();
  try {
    await client.query("BEGIN");

    const apptRes = await client.query(
      `
      SELECT
        a.id,
        a.folio,
        a.barber_id,
        a.service_id,
        a.starts_at,
        a.status,
        (a.starts_at - NOW()) >= INTERVAL '3 hours' AS can_reschedule_current,
        s.duration_minutes,
        s.name AS service_name,
        s.price_amount,
        s.currency
      FROM appointments a
      JOIN customers c ON c.id = a.customer_id
      JOIN services s ON s.id = a.service_id
      WHERE a.folio = $1
        AND c.phone_e164 = $2
      FOR UPDATE OF a
      `,
      [String(folio).trim().toUpperCase(), phoneE164]
    );

    const appt = apptRes.rows[0];
    if (!appt) {
      await client.query("ROLLBACK");
      return res.status(404).json({ error: "Cita no encontrada para este teléfono." });
    }

    if (!["pending_confirmation", "confirmed"].includes(appt.status)) {
      await client.query("ROLLBACK");
      return res.status(400).json({
        error: "Solo puedes reprogramar citas activas confirmadas o pendientes.",
      });
    }

    if (!appt.can_reschedule_current) {
      await client.query("ROLLBACK");
      return res.status(409).json({
        error:
          "La regla de 3 horas impide reprogramar esta cita cuando faltan menos de 3 horas para su inicio.",
      });
    }

    const threeHoursFromNowMs = Date.now() + 3 * 60 * 60 * 1000;
    if (newStartDate.getTime() < threeHoursFromNowMs) {
      await client.query("ROLLBACK");
      return res.status(400).json({
        error:
          "El nuevo horario debe programarse con al menos 3 horas de anticipación.",
      });
    }

    const targetBarberId = String(barberId || appt.barber_id).trim();
    const newEndDate = new Date(
      newStartDate.getTime() + Number(appt.duration_minutes) * 60 * 1000
    );

    const scheduleRes = await client.query(
      `
      SELECT
        b.id,
        b.name AS barber_name,
        b.is_active,
        bwh.start_time,
        bwh.end_time
      FROM barbers b
      LEFT JOIN barber_working_hours bwh
        ON bwh.barber_id = b.id
       AND bwh.day_of_week = EXTRACT(DOW FROM ($2::TIMESTAMPTZ AT TIME ZONE $3))::SMALLINT
      WHERE b.id = $1
      `,
      [targetBarberId, newStartDate.toISOString(), SHOP_TZ]
    );

    const barberCfg = scheduleRes.rows[0];
    if (!barberCfg || !barberCfg.is_active) {
      await client.query("ROLLBACK");
      return res.status(404).json({ error: "Barbero no disponible." });
    }

    if (!barberCfg.start_time || !barberCfg.end_time) {
      await client.query("ROLLBACK");
      return res.status(400).json({
        error: "El barbero no tiene horario laboral en la nueva fecha.",
      });
    }

    const localStart = toLocalParts(newStartDate, SHOP_TZ);
    const localEnd = toLocalParts(newEndDate, SHOP_TZ);
    const workStart = barberCfg.start_time.slice(0, 5);
    const workEnd = barberCfg.end_time.slice(0, 5);

    if (
      localStart.dateStr !== localEnd.dateStr ||
      localStart.hhmm < workStart ||
      localEnd.hhmm > workEnd
    ) {
      await client.query("ROLLBACK");
      return res.status(400).json({
        error: `El servicio excede el horario laboral (${workStart} - ${workEnd}).`,
      });
    }

    const updatedRes = await client.query(
      `
      UPDATE appointments
      SET
        barber_id = $2,
        starts_at = $3,
        ends_at = $4,
        updated_at = NOW()
      WHERE id = $1
      RETURNING folio, barber_id, service_id, starts_at, ends_at, status
      `,
      [
        appt.id,
        targetBarberId,
        newStartDate.toISOString(),
        newEndDate.toISOString(),
      ]
    );

    await client.query("COMMIT");

    return res.json({
      message: "Cita reprogramada exitosamente manteniendo la regla de 3 horas.",
      appointment: updatedRes.rows[0],
      assignedBarber: { id: barberCfg.id, name: barberCfg.barber_name },
      serviceName: appt.service_name,
      pricing: { amount: appt.price_amount, currency: appt.currency },
    });
  } catch (err) {
    await client.query("ROLLBACK");
    if (err.code === "23P01") {
      return res.status(409).json({
        error: "Ese nuevo horario ya está ocupado con el barbero seleccionado.",
      });
    }
    console.error("Error rescheduling appointment:", err);
    return res.status(500).json({ error: "No se pudo reprogramar la cita." });
  } finally {
    client.release();
  }
});

// GET /api/reports/daily?date=YYYY-MM-DD
router.get("/reports/daily", async (req, res) => {
  const date = String(req.query.date || "").trim();
  if (!/^\d{4}-\d{2}-\d{2}$/.test(date)) {
    return res.status(400).json({ error: "Parámetro requerido: date (YYYY-MM-DD)." });
  }

  try {
    const dayStartUtc = localDateAndMinutesToUTCDate(date, 0, SHOP_TZ);
    const nextDayStartUtc = localDateAndMinutesToUTCDate(date, 24 * 60, SHOP_TZ);

    const range = [dayStartUtc.toISOString(), nextDayStartUtc.toISOString()];

    const [summaryRes, appointmentsRes] = await Promise.all([
      pool.query(
        `
        SELECT
          b.name AS barber_name,
          a.status,
          COUNT(a.id)::INT AS total_appointments,
          COALESCE(SUM(s.price_amount), 0)::NUMERIC(10,2) AS total_amount
        FROM barbers b
        LEFT JOIN appointments a
          ON a.barber_id = b.id
         AND a.starts_at >= $1
         AND a.starts_at < $2
        LEFT JOIN services s ON s.id = a.service_id
        GROUP BY b.name, a.status
        ORDER BY b.name ASC, a.status ASC
        `,
        range
      ),
      pool.query(
        `
        SELECT
          a.folio,
          a.status,
          a.starts_at,
          a.ends_at,
          c.full_name AS customer_name,
          c.phone_e164,
          b.name AS barber_name,
          s.name AS service_name,
          s.duration_minutes,
          s.price_amount,
          s.currency
        FROM appointments a
        JOIN customers c ON c.id = a.customer_id
        JOIN barbers b ON b.id = a.barber_id
        JOIN services s ON s.id = a.service_id
        WHERE a.starts_at >= $1
          AND a.starts_at < $2
        ORDER BY a.starts_at ASC, b.name ASC
        `,
        range
      ),
    ]);

    return res.json({
      date,
      timezone: SHOP_TZ,
      summary: summaryRes.rows,
      appointments: appointmentsRes.rows,
    });
  } catch (err) {
    console.error("Error building daily report:", err);
    return res.status(500).json({ error: "No se pudo generar el reporte diario." });
  }
});

export default router;
