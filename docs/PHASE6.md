# Fase 6 – Pagos, gastos y rentabilidad

## Regla financiera
- **Ingreso** = `total_billed` de la orden (devengado, incluye IVA). Los pagos **nunca** se suman al ingreso.
- **Costo de la orden** = costo de repuestos (`qty × cost_price`) + costo de mano de obra (`labor_cost`) + cargos `COST`.
  Las comisiones de mecánicos se informan aparte (no se suman, para no duplicar la mano de obra).
- **Utilidad** = ingreso − costo; **margen** = utilidad / ingreso.
- **Caja** = Σ pagos; **saldo** = total − pagado.
- **Total de la orden** = (mano de obra + repuestos + cargos `INCOME` − descuento, mín. 0) × (1 + IVA); lógica pura en `OrderTotals`.

## Endpoints (`/api/v1`)
| Endpoint | Permiso |
|---|---|
| `GET /payment-methods` | autenticado |
| `GET /work-orders/{id}/payments` | `PAYMENT_CREATE` o `FINANCE_READ` |
| `POST /work-orders/{id}/payments` | `PAYMENT_CREATE` |
| `DELETE /work-orders/{id}/payments/{pid}` | `FINANCE_READ` |
| `GET/POST/PUT/DELETE /expenses` (`?category&from&to`) | lectura `EXPENSE_MANAGE`/`FINANCE_READ`; escritura `EXPENSE_MANAGE` |
| `POST/DELETE /work-orders/{id}/charges` | `ORDER_CREATE` u `ORDER_WORK` |
| `GET /finance/orders/{id}` (rentabilidad de la orden) | `FINANCE_READ` |
| `GET /finance/summary?from&to` | `FINANCE_READ` |

## Reglas de consistencia
- Un pago no puede exceder el saldo pendiente ni registrarse en una orden anulada (bloqueo pesimista de la orden para evitar carreras).
- No se puede anular una orden con pagos.
- Un recálculo no puede dejar el total por debajo de lo ya pagado.
- Los pagos se pueden registrar en órdenes entregadas (cobro posterior).
- Resumen: ingresos y costos de órdenes `DELIVERED` con `delivered_at` en el rango (zona America/Santiago); gastos por `expense_date`; caja por `paid_at`; por cobrar = saldo de órdenes `FINISHED`/`DELIVERED`.
  Utilidad neta = utilidad bruta − gastos operacionales.

## Frontend
- `/finance`: KPIs del periodo y gestión de gastos. `OrdersPage`: cargos adicionales y pagos con saldo.

## Correcciones de fases previas
- Los repositorios Spring Data de `catalog` y `report` estaban anidados en una clase; Spring Data los ignora por defecto. Ahora son interfaces de primer nivel.

## Pendiente / sin verificar
- Sin PostgreSQL: no se validaron las consultas SQL/JPQL, el bloqueo pesimista ni el mapeo de entidades.
- Tests: `FinanceConsistencyTest` (totales, límite de pago, anulada, margen). Faltan tests de integración con BD.
- Anular un pago (borrado) no deja auditoría.
