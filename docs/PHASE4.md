# Fase 4 – Catálogo, mecánicos, órdenes, repuestos, informes, adjuntos y PDF

## Endpoints (`/api/v1`)

| Módulo | Endpoints | Permiso |
|---|---|---|
| Catálogo | `GET/POST/PUT /catalog/categories`, `/catalog/services` (+`PATCH /{id}/active`), `/catalog/parts` (+`PATCH /{id}/active`, `?q=&lowStock=`) | lectura: autenticado; escritura: `CATALOG_MANAGE` |
| Inventario | `GET/POST /catalog/parts/{id}/movements` (IN, OUT, ADJUST) | `CATALOG_MANAGE` |
| Mecánicos | `GET/POST/PUT/PATCH /mechanics` | lectura: autenticado; escritura: `MECHANIC_MANAGE` |
| Orden: repuestos | `POST /work-orders/{id}/items/{itemId}/parts`, `DELETE .../parts/{lineId}` | `ORDER_WORK` |
| Orden: mecánicos | `PUT/DELETE /work-orders/{id}/mechanics/{mechanicId}` | `ORDER_CREATE` u `ORDER_WORK` |
| Diagnósticos / informes técnicos | `GET/POST/PUT/DELETE /work-orders/{id}/diagnoses`, `/technical-reports` | lectura: `ORDER_READ_ALL` o `REPORT_TECH_WRITE`; escritura: `REPORT_TECH_WRITE` |
| Adjuntos | `GET/POST /work-orders/{id}/attachments`, `GET /{aid}/content`, `PATCH /{aid}/public`, `DELETE /{aid}` | `ORDER_WORK` para escribir |
| PDF | `GET /work-orders/{id}/pdf` | `ORDER_READ_ALL` |

## Reglas
- **Inventario**: el stock solo cambia mediante movimientos. IN suma, OUT resta, ADJUST es con signo. Stock negativo → 400.
  Agregar un repuesto a una orden genera un OUT; quitarlo (o anular la orden) restituye el stock.
- **Total**: `(mano de obra + repuestos − descuento) × (1 + IVA/100)`.
- **Comisiones**: % del mecánico × mano de obra de los ítems asignados a él; se recalcula en cada cambio.
- **Adjuntos**: JPG, PNG, WEBP y PDF; se valida el tipo por magic bytes; se guarda SHA-256; etapa BEFORE/DURING/AFTER.
  Almacenamiento en disco: `${app.storage.path:./uploads}/work_order/{id}/{uuid}.ext`.
- **PDF** (OpenPDF): documento para el cliente, sin costos internos.

## Frontend
Nuevas páginas `/catalog` y `/mechanics`; `OrdersPage` ahora gestiona repuestos por ítem, servicios del catálogo,
mecánicos, adjuntos y PDF.

## Pendiente / sin verificar
- No se pudo probar contra PostgreSQL: validación Flyway/Hibernate de las nuevas entidades, jsonb, clave compuesta
  de `work_order_mechanics`, repositorios anidados y subida multipart.
- No implementado: `maintenance_templates`/`maintenance_records`, UI de informes técnicos, exposición de
  diagnósticos/adjuntos en el portal QR público.
