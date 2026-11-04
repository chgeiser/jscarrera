# Sistema Integral de Gestión – JS Carrera · Primer entregable (diseño)

## 1. Arquitectura general

Monorepo con tres contenedores desacoplados. La web pública actual (React/Vite JS, en la raíz) se conserva y se migra a `frontend/` como **sitio público** dentro de la misma SPA TypeScript (rutas `/`, `/qr/:token`, `/app/*`).

```
Internet ─HTTPS─> Nginx (frontend + proxy) ──/api──> Spring Boot ──> PostgreSQL
                     │ sirve SPA React                   │──> volumen /data/uploads (adjuntos)
                     └ /qr/:token (SPA pública)          └──> /actuator/health
```

Decisiones (ventaja / desventaja):
- **Monolito modular Spring Boot**: simple de desplegar en un VPS, transacciones ACID para finanzas y órdenes. Desventaja: escala como una unidad (suficiente para un taller).
- **JWT access corto (15 min) + refresh en cookie HttpOnly/Secure/SameSite=Strict** con tabla de refresh tokens revocables (logout real). Evita XSS sobre el refresh; requiere protección CSRF en `/auth/refresh` (SameSite + header custom).
- **Adjuntos en disco (volumen)** con metadatos en BD: sin dependencias extra; migrable a S3/MinIO tras interfaz `StorageService`.
- **Rate limiting con Bucket4j** en memoria (1 instancia). Si se escala, pasar a Redis.
- **PDF**: OpenPDF/openhtmltopdf; **Excel**: Apache POI; **QR**: ZXing.

## 2. Diagrama de componentes

```mermaid
flowchart LR
  B[Navegador / móvil] -->|HTTPS| N[Nginx + SPA React]
  N -->|/api| A[Spring Boot API]
  A --> D[(PostgreSQL)]
  A --> V[(Volumen uploads)]
  subgraph Módulos API
    AUTH[auth/seguridad] --- ORD[órdenes]
    CLI[clientes/vehículos] --- FIN[finanzas]
    QR[portal QR público] --- REP[reportes]
    ADM[administración] --- AUD[auditoría]
  end
  A --- AUTH
```

## 3. Modelo entidad-relación (PostgreSQL)

```mermaid
erDiagram
  roles ||--o{ users : tiene
  roles }o--o{ permissions : role_permissions
  users ||--o| mechanics : perfil
  customers ||--o{ vehicles : posee
  vehicles ||--o{ work_orders : ingresa
  customers ||--o{ work_orders : solicita
  work_orders ||--o{ work_order_status_history : cambios
  work_orders ||--o{ work_order_items : trabajos
  services ||--o{ work_order_items : tipo
  work_categories ||--o{ services : agrupa
  work_orders ||--o{ work_order_mechanics : asigna
  mechanics ||--o{ work_order_mechanics : trabaja
  work_order_items ||--o{ work_order_parts : usa
  spare_parts ||--o{ work_order_parts : instala
  spare_parts ||--o{ inventory_movements : mueve
  work_orders ||--o{ diagnoses : tiene
  work_orders ||--o{ technical_reports : genera
  technical_reports }o--|| maintenance_templates : usa
  vehicles ||--o{ maintenance_records : registra
  work_orders ||--o{ payments : paga
  vehicles ||--o{ qr_access_tokens : qr
  vehicles ||--o{ vehicle_history : cronologia
  work_orders ||--o{ attachments : adjuntos
  users ||--o{ audit_logs : acciones
```

Todas las tablas: `id BIGINT identity`, `created_at`, `updated_at`, `created_by`, y `deleted_at`/`active` donde aplique.

| Tabla | Campos / restricciones principales |
|---|---|
| users | username UNIQUE, email UNIQUE, password_hash (BCrypt), role_id FK, active, last_login |
| roles / permissions / role_permissions | code UNIQUE (`ORDER_CREATE`, `FINANCE_READ`…) |
| refresh_tokens | user_id, token_hash, expires_at, revoked_at |
| customers | rut UNIQUE (normalizado), nombres, razón social, phone, email, address, comuna, city, active; índice trigram en nombre |
| vehicles | plate UNIQUE (entre activos), customer_id FK NOT NULL, brand, model, year, version, type, vin UNIQUE NULL, engine_no, fuel, displacement, transmission, mileage |
| mechanics | rut UNIQUE, full_name, specialty, hired_at, status, user_id FK NULL, commission_pct |
| work_categories / services | code UNIQUE, name, est_minutes, labor_price, est_cost, active |
| work_orders | number UNIQUE (secuencia), customer_id, vehicle_id NOT NULL, status, entry_at, entry_km, fuel_level, complaint, initial_diagnosis, est_delivery, discount, total_billed |
| work_order_status_history | order_id, from/to status, changed_by, changed_at |
| work_order_items | order_id, service_id, description, diagnosis, procedure, mechanic_id, minutes_used, labor_price, labor_cost, notes, public_visible |
| work_order_mechanics | PK (order_id, mechanic_id), hours, activity, commission_amount |
| work_order_parts | item_id, part_id, qty>0, sale_price, cost_price |
| spare_parts / inventory_movements | sku UNIQUE, stock; movimientos IN/OUT/ADJUST ligados a orden |
| diagnoses / technical_reports / maintenance_records | JSONB para mediciones, códigos OBD2 y componentes; km de ejecución; próxima mantención (km/fecha); plantilla |
| maintenance_templates | name, schema JSONB |
| payments | order_id, amount>0, method, paid_at, received_by, reference; el servicio impide `SUM(payments) > total` |
| expenses | category, amount, date, description, order_id NULL |
| qr_access_tokens | vehicle_id, public_id UNIQUE (128 bits aleatorios), active, visibility JSONB, regenerated_at |
| vehicle_history | vehicle_id, order_id, type, occurred_at, km, public_summary |
| attachments | owner_type/owner_id, stage (ANTES/DURANTE/DESPUES), path, mime, size, sha256, public_visible |
| audit_logs | user_id, action, entity, entity_id, before/after JSONB, ip, at |
| workshop_settings | clave/valor (nombre, RUT, logo, horarios, colores, mano de obra) |

**Regla financiera**: *Ingreso* = total facturado de la orden (devengado); *Costo* = repuestos + materiales + mano de obra + externos; *Utilidad* = ingreso − costo; *Caja recibida* = Σ `payments`. Los pagos nunca se suman al ingreso (solo determinan saldo y caja). Reportes de ingresos usan órdenes; reportes de caja usan pagos.

Índices: `vehicles(plate)`, `customers(rut)`, `work_orders(status, entry_at)`, `work_orders(vehicle_id)`, `payments(order_id, paid_at)`, `qr_access_tokens(public_id)`, `audit_logs(entity, entity_id)`, `vehicle_history(vehicle_id, occurred_at)`.

## 4. Estructura del frontend (`frontend/`)

```
src/
  api/            cliente axios, interceptor de refresh, endpoints por módulo
  auth/           AuthContext, ProtectedRoute, usePermissions
  components/     ui/ (Button, Modal, DataTable, Toast…), layout/ (Sidebar, Topbar), charts/
  features/       dashboard, customers, vehicles, services, mechanics,
                  work-orders, technical-reports, finance, stats, admin
  pages/public/   Home (sitio actual migrado), Booking, QrPortal
  hooks/  lib/ (validación RUT, formatos)  types/  theme/
  routes.tsx  main.tsx
tests/            Vitest + Testing Library + MSW
```

## 5. Estructura del backend (`backend/`, paquete `cl.jscarrera.taller`)

```
config/ (security, cors, openapi, ratelimit)   common/ (exceptions, audit, dto, storage)
auth/ user/ role/ customer/ vehicle/ mechanic/ catalog/ workorder/
report/ inventory/ finance/ qr/ stats/ settings/ attachment/
  cada módulo: controller / service / repository / entity / dto / mapper
resources/db/migration/V1__init.sql …   application.yml (+ application-prod.yml)
test/ unit, @DataJpaTest, @WebMvcTest, Testcontainers PostgreSQL
```

## 6. Endpoints REST (prefijo `/api/v1`; listados paginados con `page,size,sort`)

| Módulo | Endpoints |
|---|---|
| Auth | POST `/auth/login`, `/auth/refresh`, `/auth/logout`; GET `/auth/me` |
| Usuarios/Roles | CRUD `/users`, `/roles`; GET `/permissions` |
| Clientes | CRUD `/customers` (`?q=`); GET `/customers/{id}/vehicles`, `/orders`, `/spending` |
| Vehículos | CRUD `/vehicles` (`?plate=`); GET `/vehicles/{id}/history`, `/maintenances` |
| Catálogo | CRUD `/categories`, `/services` (borrado lógico) |
| Mecánicos | CRUD `/mechanics`; GET `/mechanics/{id}/orders`, `/productivity` |
| Órdenes | POST/GET/PUT `/orders`; POST `/orders/{id}/status`, `/items`, `/items/{i}/parts`, `/mechanics`, `/attachments`; GET `/orders/{id}/pdf` |
| Informes | CRUD `/technical-reports`, `/maintenance-templates`, `/maintenances` |
| Inventario | CRUD `/parts`; POST `/inventory/movements` |
| Finanzas | POST/GET `/orders/{id}/payments`; CRUD `/expenses`; GET `/finance/profitability?by=order\|vehicle\|customer\|service\|mechanic` |
| QR | POST `/vehicles/{id}/qr` (generar/regenerar); PATCH `/qr/{id}` (activar, visibilidad); GET `/vehicles/{id}/qr.png\|pdf` |
| **Público** | GET `/public/v1/vehicle/{publicId}` (sin auth, rate-limited, DTO sin PII ni precios) |
| Reportes | GET `/reports/summary\|timeseries\|top-services\|top-parts\|top-mechanics`, `/reports/export?format=pdf\|xlsx` |
| Dashboard | GET `/dashboard?from&to` |
| Config | GET/PUT `/settings`; POST `/settings/logo` |
| Salud/Docs | `/actuator/health`; `/swagger-ui.html` (restringido en producción) |

## 7. Matriz de roles y permisos

| Permiso | Admin | Recepción | Mecánico | Gerencia |
|---|:-:|:-:|:-:|:-:|
| Usuarios / roles / configuración | ✔ | | | |
| Clientes y vehículos (CRUD) | ✔ | ✔ | lectura | lectura |
| Crear orden | ✔ | ✔ | | |
| Ver órdenes | todas | todas | asignadas | todas |
| Diagnósticos, trabajos, repuestos, fotos, informes | ✔ | | ✔ (asignadas) | |
| Cambiar estado | ✔ | parcial (Recibida/Entregada/Cancelada) | parcial (diagnóstico→finalizada) | |
| Registrar pagos | ✔ | ✔ (con `PAYMENT_CREATE`) | | |
| Finanzas / rentabilidad / gastos | ✔ | | | ✔ |
| Dashboard y reportes | ✔ | básico | | ✔ |
| Gestión QR | ✔ | ✔ | | |
| Personal / comisiones | ✔ | | | lectura |

Se aplica con `@PreAuthorize("hasAuthority('X')")` más verificación de propiedad en servicio (mecánico solo órdenes asignadas). Permisos editables desde la UI.

## 8. Flujo de órdenes de trabajo

```mermaid
stateDiagram-v2
  [*] --> Recibida
  Recibida --> PendienteDiagnostico
  PendienteDiagnostico --> EnDiagnostico
  EnDiagnostico --> EsperandoAutorizacion
  EsperandoAutorizacion --> EsperandoRepuestos
  EsperandoAutorizacion --> EnReparacion
  EsperandoRepuestos --> EnReparacion
  EnReparacion --> EnPruebas
  EnPruebas --> EnReparacion
  EnPruebas --> Finalizada
  Finalizada --> Entregada
  Recibida --> Cancelada
  PendienteDiagnostico --> Cancelada
  EnDiagnostico --> Cancelada
  EsperandoAutorizacion --> Cancelada
  EsperandoRepuestos --> Cancelada
  EnReparacion --> Cancelada
```

Reglas: transiciones validadas por una máquina de estados en el servicio; cada cambio escribe `work_order_status_history` (fecha, usuario); `Entregada` exige saldo = 0 (o autorización explícita de admin); al finalizar se crea `vehicle_history` y se actualiza el km del vehículo; el consumo de repuestos descuenta stock en la misma transacción; la creación de orden es transaccional (número por secuencia).

## 9. Funcionamiento del código QR

1. Admin/recepción genera el QR del vehículo → `public_id` aleatorio de 128 bits (SecureRandom, base64url), sin relación con IDs de BD.
2. URL: `https://dominio/qr/{publicId}` → SPA pública → `GET /public/v1/vehicle/{publicId}`.
3. La respuesta es un DTO específico (marca, modelo, patente, km, historial publicable, fotos con `public_visible`, recomendaciones, próxima mantención). **Nunca** RUT/nombre/teléfono, precios, costos ni utilidades; la visibilidad por sección se configura en `qr_access_tokens.visibility`.
4. Seguridad: 404 uniforme para token inválido/desactivado, rate limit por IP (p. ej. 30/min) con bloqueo progresivo, `Cache-Control` corto, `X-Robots-Tag: noindex`, cabeceras de seguridad, imágenes con URL firmada temporal.
5. Regenerar invalida el token anterior de inmediato; descarga PNG/PDF imprimible con el logo del taller.

## 10. Docker Compose

```
services:
  database: postgres:16-alpine, volumen pgdata, healthcheck pg_isready, red internal
  backend:  build backend/ (multi-stage JDK21→JRE), depende de database healthy,
            env desde .env, volumen uploads, healthcheck /actuator/health, red internal
  frontend: build frontend/ (node build → nginx), puertos 80/443, proxy /api → backend,
            HTTPS con Let's Encrypt (certbot), redes internal+public
  backup:   (opcional) cron pg_dump diario con retención → volumen backups
networks: internal (db+backend), public (frontend)
volumes:  pgdata, uploads, backups
```

Entregables: `docker-compose.yml`, `docker-compose.prod.yml`, `.env.example`, `nginx.conf`, `docs/BACKUP.md`. Arranque: `docker compose up -d --build`.

## 11. Plan por fases

| Fase | Contenido | Criterio de salida |
|---|---|---|
| 1 | Estructura monorepo, migración del sitio actual a TS en `frontend/`, esqueleto Spring Boot, Flyway V1, Docker Compose | `docker compose up` levanta 3 servicios sanos |
| 2 | Login JWT, usuarios/roles/permisos, ajustes del taller, layout ERP, tema claro/oscuro | Login y permisos verificados con tests |
| 3 | Clientes (validación RUT), vehículos, historial | CRUD + búsquedas + tests |
| 4 | Catálogo, mecánicos, órdenes, estados, repuestos/inventario, informes, adjuntos, PDF | Flujo completo orden→entrega |
| 5 | Portal QR | Tests de no-exposición de PII/precios y rate limit |
| 6 | Pagos, gastos, rentabilidad | Consistencia costos/ingresos/pagos testeada |
| 7 | Dashboard, reportes, export PDF/Excel | KPIs cuadran con los datos |
| 8 | Pruebas integrales, seguridad, optimización, HTTPS, guía VPS | Checklist de producción |

## Puntos a confirmar antes de la Fase 1
- Patente: ¿única entre vehículos activos? (propuesto: sí).
- Impuestos: ¿IVA 19 % sobre el total facturado? ¿Boleta/factura electrónica fuera de alcance?
- Sitio actual: ¿migrarlo a TypeScript dentro de `frontend/` (propuesto) y reemplazar el agendamiento en `localStorage` por citas en el backend?
- Dominio/VPS y proveedor de HTTPS (Let's Encrypt propuesto).
