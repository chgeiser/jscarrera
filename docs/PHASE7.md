# Fase 7 – Dashboard, reportes y exportación PDF/Excel

## Endpoints

| Método | Ruta | Permiso |
|---|---|---|
| GET | `/api/v1/dashboard?from&to` | `DASHBOARD_READ` (los KPIs financieros y la serie mensual solo se incluyen con `FINANCE_READ`; si no, vienen `null`) |
| GET | `/api/v1/reports/{type}?format=json\|xlsx\|pdf&from&to` | `REPORT_READ` (`PROFITABILITY` y `EXPENSES` además exigen `FINANCE_READ`, si no → 403) |

Rango por defecto: mes en curso. `type`: `ORDERS`, `PROFITABILITY`, `MECHANICS`, `INVENTORY`, `EXPENSES`.
Cada reporte incluye fila de totales; Excel con Apache POI (`poi-ooxml` 5.5.1, nueva dependencia) y PDF con OpenPDF (A4 horizontal).

## KPIs que cuadran con los datos

Dashboard, `/finance/summary` y el reporte de rentabilidad usan la misma fuente: `ProfitabilityService.delivered(from, to)` (órdenes ENTREGADAS por `delivered_at`, zona America/Santiago). Ingreso = `total_billed`; costo = repuestos + mano de obra + cargos COST; utilidad neta = utilidad bruta − gastos operacionales.

Tests (`ReportsTest`): los totales del reporte de rentabilidad son la suma de las filas y utilidad = ingresos − costos; el XLSX contiene encabezados, filas y totales; el PDF se genera; los reportes financieros están marcados como restringidos.

## Frontend

- `/dashboard`: KPIs, órdenes por estado, servicios más vendidos, gráfico 6 meses (ingresos vs. caja) y filtro de fechas. Sin `DASHBOARD_READ` muestra la bienvenida.
- `/reports` (`REPORT_READ`): selector de reporte, rango, vista previa y descarga Excel/PDF.

## No verificado

No hay PostgreSQL disponible en el entorno: el SQL (JdbcTemplate) de dashboard y reportes no se ejecutó contra una base real; solo compila y se prueban totales, exportadores y reglas de permisos.
