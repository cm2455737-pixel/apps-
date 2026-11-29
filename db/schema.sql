-- Esquema relacional para Catrin Men's Barbershop
CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE EXTENSION IF NOT EXISTS btree_gist;

CREATE TABLE IF NOT EXISTS customers (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  full_name TEXT NOT NULL,
  phone_e164 TEXT NOT NULL UNIQUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS barbers (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name TEXT NOT NULL UNIQUE,
  specialty TEXT,
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS services (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  name TEXT NOT NULL UNIQUE,
  duration_minutes INTEGER NOT NULL CHECK (duration_minutes > 0),
  price_amount NUMERIC(10, 2) NOT NULL CHECK (price_amount >= 0),
  currency CHAR(3) NOT NULL DEFAULT 'USD',
  is_active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- day_of_week: 0 = Domingo, 1 = Lunes ... 6 = Sábado
CREATE TABLE IF NOT EXISTS barber_working_hours (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  barber_id UUID NOT NULL REFERENCES barbers(id) ON DELETE CASCADE,
  day_of_week SMALLINT NOT NULL CHECK (day_of_week BETWEEN 0 AND 6),
  start_time TIME NOT NULL,
  end_time TIME NOT NULL,
  CHECK (end_time > start_time),
  UNIQUE (barber_id, day_of_week)
);

CREATE TABLE IF NOT EXISTS appointments (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  folio TEXT NOT NULL UNIQUE,
  customer_id UUID NOT NULL REFERENCES customers(id) ON DELETE RESTRICT,
  barber_id UUID NOT NULL REFERENCES barbers(id) ON DELETE RESTRICT,
  service_id UUID NOT NULL REFERENCES services(id) ON DELETE RESTRICT,
  starts_at TIMESTAMPTZ NOT NULL,
  ends_at TIMESTAMPTZ NOT NULL,
  status TEXT NOT NULL DEFAULT 'confirmed'
    CHECK (status IN ('pending_confirmation', 'confirmed', 'completed', 'cancelled', 'no_show')),
  cancellation_reason TEXT,
  cancelled_at TIMESTAMPTZ,
  late_cancellation_fee_applied BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  CHECK (ends_at > starts_at),
  CONSTRAINT no_overlapping_active_appointments
    EXCLUDE USING gist (
      barber_id WITH =,
      tstzrange(starts_at, ends_at, '[)') WITH &&
    )
    WHERE (status IN ('pending_confirmation', 'confirmed'))
);

CREATE INDEX IF NOT EXISTS idx_appointments_barber_starts ON appointments (barber_id, starts_at);
CREATE INDEX IF NOT EXISTS idx_appointments_customer_starts ON appointments (customer_id, starts_at);

-- Datos semilla: Servicios
INSERT INTO services (name, duration_minutes, price_amount, currency)
VALUES
  ('Corte clásico', 45, 25.00, 'USD'),
  ('Corte + barba', 60, 40.00, 'USD'),
  ('Arreglo de barba', 30, 20.00, 'USD'),
  ('Corte infantil', 45, 20.00, 'USD')
ON CONFLICT (name) DO UPDATE
SET duration_minutes = EXCLUDED.duration_minutes,
    price_amount = EXCLUDED.price_amount,
    is_active = TRUE;

-- Datos semilla: Barberos
INSERT INTO barbers (name, specialty)
VALUES
  ('Catrin', 'Navaja clásica & cortes de autor'),
  ('Marco', 'Fade & texturizado'),
  ('Javi', 'Barba & perfilado tradicional'),
  ('Diego', 'Cortes clásicos & tijera'),
  ('Rafa', 'Skin fade & diseño'),
  ('Leo', 'Estilo moderno & infantil')
ON CONFLICT (name) DO UPDATE
SET specialty = EXCLUDED.specialty,
    is_active = TRUE;

-- Horario laboral: Lunes (1) a Sábado (6) de 10:00 a 20:00 (Cerrado Domingos)
INSERT INTO barber_working_hours (barber_id, day_of_week, start_time, end_time)
SELECT b.id, d.dow, TIME '10:00', TIME '20:00'
FROM barbers b
CROSS JOIN (VALUES (1), (2), (3), (4), (5), (6)) AS d(dow)
ON CONFLICT (barber_id, day_of_week) DO UPDATE
SET start_time = EXCLUDED.start_time,
    end_time = EXCLUDED.end_time;
