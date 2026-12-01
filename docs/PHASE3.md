# Fase 3 – Clientes, Vehículos, QR y Órdenes de trabajo

Todo el backend está alineado con el esquema `V1__init.sql` (fuente de verdad, `ddl-auto: validate`).

## Endpoints (`/api/v1`)

| Recurso | Endpoints | Permisos |
|---|---|---|
| Clientes | `GET/POST /customers`, `GET/PUT /customers/{id}` | CUSTOMER_READ / CUSTOMER_WRITE |
| Vehículos | `GET/POST /vehicles`, `GET/PUT /vehicles/{id}`, `PATCH /vehicles/{id}/active` | VEHICLE_READ / VEHICLE_WRITE |
| QR | `GET/POST/DELETE /vehicles/{id}/qr`, `PUT /vehicles/{id}/qr/visibility` | QR_MANAGE |
| Órdenes | `GET /work-orders`, `GET /work-orders/{id}` | ORDER_READ_ALL |
| | `POST /work-orders`, `PUT /work-orders/{id}` | ORDER_CREATE |
| | `POST /work-orders/{id}/status` | ORDER_STATUS |
| | `POST/PUT/DELETE /work-orders/{id}/items[/{itemId}]` | ORDER_WORK |
| Público | `GET /public/v1/...` (token QR, sin PII ni precios) | — |

## Reglas de negocio

- RUT normalizado (`RutUtil`); patente en mayúsculas sin espacios/guiones; patente y VIN activos únicos (409).
- La OT exige vehículo activo perteneciente al cliente; el kilometraje de ingreso actualiza el vehículo.
- Estados: RECEIVED → PENDING_DIAGNOSIS → IN_DIAGNOSIS → AWAITING_APPROVAL → AWAITING_PARTS → IN_REPAIR → IN_TESTING → FINISHED → DELIVERED (CANCELLED desde estados abiertos). Cada cambio queda en el historial.
- OT cerradas no admiten edición de ítems.
- Total = (Σ mano de obra − descuento) × (1 + IVA/100).

## Frontend

Páginas `/customers`, `/vehicles` y `/orders` (con detalle, cambio de estado e ítems), protegidas por permisos.

## Pendiente / notas

- No se pudieron ejecutar localmente los tests con base de datos (sin Postgres): `AuthControllerTest` y `ApplicationIntegrationTest`. La validación Flyway/Hibernate de las nuevas entidades (jsonb del QR, `number` de la OT) debe confirmarse con Postgres.
- Edición de clientes/vehículos, gestión de QR y edición/eliminación de ítems en la UI quedan para una siguiente iteración.
