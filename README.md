# Catrin Men's Barbershop — Sistema Completo de Reservas

Proyecto completo (PostgreSQL + Node.js/Express + Frontend ES Modules + Bootstrap 5) para **Catrin Men's Barbershop**.

## Características principales
- **Catálogo de servicios y barberos:** Corte clásico ($25 / 45m), Corte + barba ($40 / 60m), Arreglo de barba ($20 / 30m), Corte infantil ($20 / 45m) y barberos (Catrin, Marco, Javi, Diego, Rafa, Leo).
- **Disponibilidad inteligente (`GET /api/availability`):** Soporta barbero específico o `"Sin preferencia"` (`barberId=any`).
- **Creación de citas (`POST /api/appointments`):** Prevención de traslapes a nivel de base de datos (`EXCLUDE USING gist`) y asignación automática con balanceo de carga cuando el cliente elige `"Sin preferencia"`.
- **Consulta por teléfono (`GET /api/appointments/active`):** Permite ver citas activas próximas ingresando solo el número telefónico.
- **Regla de 3 horas en cancelación y reprogramación (`PATCH /api/appointments/:folio/cancel` y `PATCH /api/appointments/:folio/reschedule`):** Valida que la operación se realice con al menos 3 horas de anticipación.
- **Comprobante e integración con Instagram:** Muestra el barbero asignado real y genera mensaje listo para enviar al DM.

## Estructura del proyecto
- `db/schema.sql`: Esquema relacional en PostgreSQL, restricciones `EXCLUDE` y datos semilla.
- `backend/package.json`: Dependencias del servidor (`express`, `pg`, `cors`, `dotenv`).
- `backend/.env.example`: Variables de entorno de ejemplo.
- `backend/src/server.js`: Servidor principal Express.
- `backend/src/utils/time.js`: Utilidades de zona horaria (`America/Hermosillo`), teléfonos E.164 y folios.
- `backend/src/routes/appointments.js`: Endpoints de catálogo, disponibilidad, creación, consulta activa, cancelación, reprogramación y reporte diario.
- `frontend/index.html`: Interfaz completa con Bootstrap 5 en tema oscuro elegante (*Playfair Display* + *Plus Jakarta Sans*).
- `frontend/js/loadingIndicators.js`: Controlador de spinners de carga.
- `frontend/js/catrinBookingModule.js`: Lógica de reservas, comprobante e Instagram.
- `frontend/js/activeAppointments.js`: Consulta de citas activas por teléfono.
- `frontend/js/rescheduleAppointment.js`: Flujo de reprogramación con regla de 3 horas.
- `frontend/js/cancelSync.js`: Sincronización entre cancelación y lista de citas activas.
