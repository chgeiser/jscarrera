import React, { useCallback, useEffect, useState } from 'react';
import axios from 'axios';
import {
  Attachment, CatalogService, Customer, Mechanic, PaymentMethod, PaymentsView, SparePart, Vehicle, WorkOrderDetail, WorkOrderSummary,
  catalogApi, customersApi, financeApi, mechanicsApi, vehiclesApi, workOrdersApi,
} from '../../api/domain';
import { api } from '../../api/client';
import { usePermissions } from '../../hooks/usePermissions';

const msg = (e: unknown) => (axios.isAxiosError(e) ? (e.response?.data?.message ?? e.message) : String(e));

type EditFields = {
  fuelLevel: string;
  customerComplaint: string;
  initialDiagnosis: string;
  notes: string;
  estimatedDelivery: string;
  discount: string;
  taxRate: string;
};

const editFields = (detail: WorkOrderDetail): EditFields => ({
  fuelLevel: detail.fuelLevel ?? '',
  customerComplaint: detail.customerComplaint ?? '',
  initialDiagnosis: detail.initialDiagnosis ?? '',
  notes: detail.notes ?? '',
  estimatedDelivery: detail.order.estimatedDelivery ?? '',
  discount: String(detail.discount),
  taxRate: String(detail.taxRate),
});

const validInstant = (value: string) => {
  const match = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2}):(\d{2})(?:\.\d{1,9})?(Z|[+-]\d{2}:\d{2})$/.exec(value);
  if (!match) return false;
  const [, y, m, d, h, min, s, zone] = match;
  const year = Number(y), month = Number(m), day = Number(d);
  const leap = year % 4 === 0 && (year % 100 !== 0 || year % 400 === 0);
  const days = [31, leap ? 29 : 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31];
  const zoneHour = zone === 'Z' ? 0 : Number(zone.slice(1, 3));
  const zoneMinute = zone === 'Z' ? 0 : Number(zone.slice(4, 6));
  return month >= 1 && month <= 12 && day >= 1 && day <= days[month - 1]
    && Number(h) <= 23 && Number(min) <= 59 && Number(s) <= 59
    && zoneHour <= 18 && zoneMinute <= 59 && (zoneHour !== 18 || zoneMinute === 0);
};

export const OrdersPage: React.FC = () => {
  const [orders, setOrders] = useState<WorkOrderSummary[]>([]);
  const [detail, setDetail] = useState<WorkOrderDetail | null>(null);
  const [customers, setCustomers] = useState<Customer[]>([]);
  const [vehicles, setVehicles] = useState<Vehicle[]>([]);
  const [form, setForm] = useState({ customerId: '', vehicleId: '', complaint: '' });
  const [item, setItem] = useState({ serviceId: '', mechanicId: '', description: '', laborPrice: '' });
  const [services, setServices] = useState<CatalogService[]>([]);
  const [partsCatalog, setPartsCatalog] = useState<SparePart[]>([]);
  const [mechanics, setMechanics] = useState<Mechanic[]>([]);
  const [attachments, setAttachments] = useState<Attachment[]>([]);
  const [partForm, setPartForm] = useState<Record<number, { partId: string; quantity: string }>>({});
  const [mech, setMech] = useState({ mechanicId: '', hoursWorked: '' });
  const [stage, setStage] = useState('');
  const [charge, setCharge] = useState<{ kind: 'INCOME' | 'COST'; concept: string; amount: string }>({ kind: 'INCOME', concept: '', amount: '' });
  const [payView, setPayView] = useState<PaymentsView | null>(null);
  const [payMethods, setPayMethods] = useState<PaymentMethod[]>([]);
  const [payForm, setPayForm] = useState({ methodId: '', amount: '', reference: '' });
  const [error, setError] = useState('');
  const [edit, setEdit] = useState<{ original: WorkOrderDetail; fields: EditFields } | null>(null);
  const [saving, setSaving] = useState(false);
  const { hasPermission } = usePermissions();
  const canReadCustomers = hasPermission('CUSTOMER_READ');
  const canCreatePayment = hasPermission('PAYMENT_CREATE');
  const canReadPayments = canCreatePayment || hasPermission('FINANCE_READ');

  const load = useCallback(async () => {
    try {
      setOrders((await workOrdersApi.list()).content);
    } catch (e) {
      setError(msg(e));
    }
  }, []);

  useEffect(() => { void load(); }, [load]);
  useEffect(() => {
    if (canReadCustomers) customersApi.list().then((p) => setCustomers(p.content)).catch((e) => setError(msg(e)));
  }, [canReadCustomers]);
  useEffect(() => {
    catalogApi.services().then((p) => setServices(p.content)).catch(() => undefined);
    catalogApi.parts().then((p) => setPartsCatalog(p.content)).catch(() => undefined);
    mechanicsApi.list().then(setMechanics).catch(() => undefined);
  }, []);
  useEffect(() => {
    if (detail) workOrdersApi.attachments(detail.order.id).then(setAttachments).catch(() => setAttachments([]));
  }, [detail?.order.id]);
  useEffect(() => {
    if (!detail || !canReadPayments) {
      setPayView(null);
      return;
    }
    financeApi.payments(detail.order.id).then(setPayView).catch(() => setPayView(null));
  }, [detail?.order.id, detail?.order.totalBilled, canReadPayments]);
  useEffect(() => {
    if (canCreatePayment) financeApi.methods().then(setPayMethods).catch((e) => setError(msg(e)));
  }, [canCreatePayment]);
  useEffect(() => {
    if (form.customerId) {
      vehiclesApi.list('', Number(form.customerId)).then((p) => setVehicles(p.content)).catch(() => undefined);
    } else {
      setVehicles([]);
    }
  }, [form.customerId]);

  const run = async (fn: () => Promise<WorkOrderDetail | void>) => {
    setError('');
    try {
      const d = await fn();
      if (d) setDetail(d);
      await load();
    } catch (e) {
      setError(msg(e));
    }
  };

  const create = (e: React.FormEvent) => {
    e.preventDefault();
    void run(async () => {
      const d = await workOrdersApi.create({
        customerId: Number(form.customerId),
        vehicleId: Number(form.vehicleId),
        customerComplaint: form.complaint || undefined,
      });
      setForm({ customerId: '', vehicleId: '', complaint: '' });
      return d;
    });
  };

  const saveEdit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!edit || saving) return;
    const { original, fields } = edit;
    if (fields.fuelLevel.length > 20) {
      setError('El nivel de combustible no puede superar 20 caracteres.');
      return;
    }
    if (fields.estimatedDelivery && !validInstant(fields.estimatedDelivery)) {
      setError('La fecha estimada debe ser válida e incluir zona horaria, por ejemplo 2026-02-01T12:30:00Z o con offset -03:00.');
      return;
    }
    for (const [label, value] of [['Descuento', fields.discount], ['Impuesto', fields.taxRate]]) {
      if (!value.trim() || !Number.isFinite(Number(value)) || Number(value) < 0) {
        setError(`${label} debe ser un número mayor o igual a cero.`);
        return;
      }
    }
    const initial = editFields(original);
    const textValue = (field: 'fuelLevel' | 'customerComplaint' | 'initialDiagnosis' | 'notes') =>
      fields[field] === initial[field] ? original[field] ?? null : fields[field] || null;
    setSaving(true);
    setError('');
    try {
      const { data } = await api.put<WorkOrderDetail>(`/work-orders/${original.order.id}`, {
        fuelLevel: textValue('fuelLevel'),
        customerComplaint: textValue('customerComplaint'),
        initialDiagnosis: textValue('initialDiagnosis'),
        notes: textValue('notes'),
        estimatedDelivery: fields.estimatedDelivery === initial.estimatedDelivery
          ? original.order.estimatedDelivery : fields.estimatedDelivery || null,
        discount: fields.discount === initial.discount ? original.discount : Number(fields.discount),
        taxRate: fields.taxRate === initial.taxRate ? original.taxRate : Number(fields.taxRate),
      });
      setDetail(data);
      setEdit(null);
      await load();
    } catch (err) {
      setError(msg(err));
    } finally {
      setSaving(false);
    }
  };

  const cancelOrder = () => {
    if (!detail || saving || !detail.nextStatuses.includes('CANCELLED') || detail.paidTotal > 0) return;
    if (!window.confirm(`¿Anular la OT ${detail.order.number}? Esta acción no elimina la orden.`)) return;
    setSaving(true);
    void run(() => workOrdersApi.changeStatus(detail.order.id, 'CANCELLED')).finally(() => setSaving(false));
  };

  const addItem = (e: React.FormEvent) => {
    e.preventDefault();
    if (!detail) return;
    void run(async () => {
      const d = await workOrdersApi.addItem(detail.order.id, {
        description: item.description,
        laborPrice: item.laborPrice ? Number(item.laborPrice) : undefined,
        serviceId: item.serviceId ? Number(item.serviceId) : undefined,
        mechanicId: item.mechanicId ? Number(item.mechanicId) : undefined,
      });
      setItem({ serviceId: '', mechanicId: '', description: '', laborPrice: '' });
      return d;
    });
  };

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900 dark:text-white">Órdenes de trabajo</h1>
      {error && <p role="alert" className="text-red-600">{error}</p>}
      {hasPermission('ORDER_CREATE') && (
        <form onSubmit={create} className="flex flex-wrap gap-2">
          <select className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" required value={form.customerId} onChange={(e) => setForm({ ...form, customerId: e.target.value, vehicleId: '' })}>
            <option value="">Cliente…</option>
            {customers.map((c) => <option key={c.id} value={c.id}>{c.rut} - {c.firstName} {c.lastName}</option>)}
          </select>
          <select className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" required value={form.vehicleId} onChange={(e) => setForm({ ...form, vehicleId: e.target.value })}>
            <option value="">Vehículo…</option>
            {vehicles.map((v) => <option key={v.id} value={v.id}>{v.plate} - {v.brand} {v.model}</option>)}
          </select>
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Motivo de ingreso" value={form.complaint} onChange={(e) => setForm({ ...form, complaint: e.target.value })} />
          <button className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">Crear OT</button>
        </form>
      )}
      <table className="w-full">
        <thead><tr><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">N°</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Estado</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Ingreso</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Total</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100"></th></tr></thead>
        <tbody>
          {orders.map((o) => (
            <tr key={o.id} className="border-t dark:border-gray-700">
              <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{o.number}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{o.statusLabel}</td>
              <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{new Date(o.entryAt).toLocaleDateString()}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{o.totalBilled}</td>
              <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100"><button className="text-blue-600 underline" disabled={saving} onClick={() => { setEdit(null); void run(() => workOrdersApi.get(o.id)); }}>Ver</button></td>
            </tr>
          ))}
        </tbody>
      </table>

      {detail && (
        <section className="border rounded p-4 space-y-3 dark:border-gray-700">
          <h2 className="text-xl font-semibold text-gray-900 dark:text-white">
            OT {detail.order.number} - {detail.order.statusLabel}
          </h2>
          {detail.customerComplaint && <p className="text-gray-700 dark:text-gray-300">{detail.customerComplaint}</p>}
          {hasPermission('ORDER_CREATE') && detail.order.status !== 'DELIVERED' && detail.order.status !== 'CANCELLED' && (
            edit === null ? (
              <button type="button" className="text-blue-600 underline" onClick={() => { setError(''); setEdit({ original: detail, fields: editFields(detail) }); }}>Editar</button>
            ) : (
              <form noValidate onSubmit={(e) => void saveEdit(e)} className="flex flex-wrap gap-2">
                <label className="text-gray-900 dark:text-gray-100">
                  Nivel de combustible
                  <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" maxLength={20} value={edit.fields.fuelLevel} onChange={(e) => setEdit({ ...edit, fields: { ...edit.fields, fuelLevel: e.target.value } })} />
                </label>
                <label className="text-gray-900 dark:text-gray-100">
                  Motivo de ingreso
                  <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" value={edit.fields.customerComplaint} onChange={(e) => setEdit({ ...edit, fields: { ...edit.fields, customerComplaint: e.target.value } })} />
                </label>
                <label className="text-gray-900 dark:text-gray-100">
                  Diagnóstico inicial
                  <textarea className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" value={edit.fields.initialDiagnosis} onChange={(e) => setEdit({ ...edit, fields: { ...edit.fields, initialDiagnosis: e.target.value } })} />
                </label>
                <label className="text-gray-900 dark:text-gray-100">
                  Notas
                  <textarea className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" value={edit.fields.notes} onChange={(e) => setEdit({ ...edit, fields: { ...edit.fields, notes: e.target.value } })} />
                </label>
                <label className="text-gray-900 dark:text-gray-100">
                  Fecha estimada (ISO 8601 con zona horaria)
                  <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="2026-02-01T12:30:00-03:00" value={edit.fields.estimatedDelivery} onChange={(e) => setEdit({ ...edit, fields: { ...edit.fields, estimatedDelivery: e.target.value } })} />
                </label>
                <label className="text-gray-900 dark:text-gray-100">
                  Descuento
                  <input type="number" min="0" step="any" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" value={edit.fields.discount} onChange={(e) => setEdit({ ...edit, fields: { ...edit.fields, discount: e.target.value } })} />
                </label>
                <label className="text-gray-900 dark:text-gray-100">
                  Impuesto
                  <input type="number" min="0" step="any" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" value={edit.fields.taxRate} onChange={(e) => setEdit({ ...edit, fields: { ...edit.fields, taxRate: e.target.value } })} />
                </label>
                <button type="submit" disabled={saving} className="bg-blue-600 text-white rounded px-4 py-2">Guardar cambios</button>
                <button type="button" disabled={saving} onClick={() => { setEdit(null); setError(''); }}>Cancelar edición</button>
              </form>
            )
          )}
          {hasPermission('ORDER_STATUS') && (
            <div className="flex flex-wrap gap-2">
              {detail.nextStatuses.filter((s) => s !== 'CANCELLED').map((s) => (
                <button key={s} className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" onClick={() => void run(() => workOrdersApi.changeStatus(detail.order.id, s))}>{s}</button>
              ))}
              {detail.nextStatuses.includes('CANCELLED') && (
                <button type="button" disabled={saving || detail.paidTotal > 0} title={detail.paidTotal > 0 ? 'No se puede anular una orden con pagos registrados' : undefined} className="bg-red-700 text-white rounded px-4 py-2 disabled:opacity-50" onClick={cancelOrder}>Anular</button>
              )}
              {detail.nextStatuses.includes('CANCELLED') && detail.paidTotal > 0 && <p className="text-gray-700 dark:text-gray-300">No se puede anular una orden con pagos registrados.</p>}
            </div>
          )}
          <p className="text-gray-900 dark:text-gray-100">
            Mano de obra: {detail.laborTotal} · Repuestos: {detail.partsTotal} · Total: {detail.order.totalBilled}
          </p>
          <button className="text-blue-600 underline" onClick={() => void workOrdersApi.openBlob(`/work-orders/${detail.order.id}/pdf`).catch((e) => setError(msg(e)))}>
            Ver PDF
          </button>

          <div className="space-y-3">
            {detail.items.map((i) => (
              <div key={i.id} className="border rounded p-3 dark:border-gray-700">
                <div className="flex justify-between text-gray-900 dark:text-gray-100">
                  <span>{i.description} - {i.laborPrice}</span>
                  {hasPermission('ORDER_WORK') && (
                    <button className="text-red-600" onClick={() => void run(() => workOrdersApi.removeItem(detail.order.id, i.id))}>Quitar</button>
                  )}
                </div>
                <ul className="list-disc pl-5 text-gray-700 dark:text-gray-300">
                  {i.parts.map((p) => (
                    <li key={p.id}>
                      {p.description} x{p.quantity} - {p.salePrice}{' '}
                      {hasPermission('ORDER_WORK') && (
                        <button className="text-red-600" onClick={() => void run(() => workOrdersApi.removePart(detail.order.id, i.id, p.id))}>×</button>
                      )}
                    </li>
                  ))}
                </ul>
                {hasPermission('ORDER_WORK') && (
                  <form className="flex gap-2 mt-2" onSubmit={(e) => {
                    e.preventDefault();
                    const pf = partForm[i.id];
                    if (!pf?.partId) return;
                    void run(async () => {
                      const d = await workOrdersApi.addPart(detail.order.id, i.id, { partId: Number(pf.partId), quantity: Number(pf.quantity || 1) });
                      setPartForm({ ...partForm, [i.id]: { partId: '', quantity: '' } });
                      return d;
                    });
                  }}>
                    <select className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" value={partForm[i.id]?.partId ?? ''} onChange={(e) => setPartForm({ ...partForm, [i.id]: { partId: e.target.value, quantity: partForm[i.id]?.quantity ?? '' } })}>
                      <option value="">Repuesto…</option>
                      {partsCatalog.map((p) => <option key={p.id} value={p.id}>{p.name} (stock {p.stock})</option>)}
                    </select>
                    <input className="border rounded px-3 py-2 w-24 dark:bg-gray-800 dark:border-gray-600 dark:text-white" type="number" min="0.01" step="0.01" placeholder="Cant."
                      value={partForm[i.id]?.quantity ?? ''} onChange={(e) => setPartForm({ ...partForm, [i.id]: { partId: partForm[i.id]?.partId ?? '', quantity: e.target.value } })} />
                    <button className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">Agregar repuesto</button>
                  </form>
                )}
              </div>
            ))}
          </div>

          {hasPermission('ORDER_WORK') && (
            <form onSubmit={addItem} className="flex flex-wrap gap-2">
              <select className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" value={item.serviceId} onChange={(e) => {
                const s = services.find((x) => String(x.id) === e.target.value);
                setItem({ ...item, serviceId: e.target.value, description: s ? s.name : item.description, laborPrice: s ? String(s.laborPrice) : item.laborPrice });
              }}>
                <option value="">Servicio (opcional)…</option>
                {services.map((s) => <option key={s.id} value={s.id}>{s.code} - {s.name}</option>)}
              </select>
              <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Trabajo realizado" required value={item.description} onChange={(e) => setItem({ ...item, description: e.target.value })} />
              <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Precio mano de obra" type="number" min="0" value={item.laborPrice} onChange={(e) => setItem({ ...item, laborPrice: e.target.value })} />
              <select className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" value={item.mechanicId} onChange={(e) => setItem({ ...item, mechanicId: e.target.value })}>
                <option value="">Mecánico…</option>
                {mechanics.map((m) => <option key={m.id} value={m.id}>{m.fullName}</option>)}
              </select>
              <button className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">Agregar ítem</button>
            </form>
          )}

          <div className="space-y-2">
            <h3 className="font-semibold text-gray-900 dark:text-white">Mecánicos asignados</h3>
            <ul className="list-disc pl-5 text-gray-700 dark:text-gray-300">
              {detail.mechanics.map((m) => (
                <li key={m.mechanicId}>
                  {m.fullName} - {m.hoursWorked} h - comisión {m.commissionAmount}{' '}
                  {hasPermission('ORDER_WORK') && (
                    <button className="text-red-600" onClick={() => void run(() => workOrdersApi.unassignMechanic(detail.order.id, m.mechanicId))}>×</button>
                  )}
                </li>
              ))}
            </ul>
            {(hasPermission('ORDER_WORK') || hasPermission('ORDER_CREATE')) && (
              <form className="flex gap-2" onSubmit={(e) => {
                e.preventDefault();
                void run(async () => {
                  const d = await workOrdersApi.assignMechanic(detail.order.id, Number(mech.mechanicId), { hoursWorked: Number(mech.hoursWorked || 0) });
                  setMech({ mechanicId: '', hoursWorked: '' });
                  return d;
                });
              }}>
                <select className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" required value={mech.mechanicId} onChange={(e) => setMech({ ...mech, mechanicId: e.target.value })}>
                  <option value="">Mecánico…</option>
                  {mechanics.map((m) => <option key={m.id} value={m.id}>{m.fullName}</option>)}
                </select>
                <input className="border rounded px-3 py-2 w-24 dark:bg-gray-800 dark:border-gray-600 dark:text-white" type="number" min="0" step="0.25" placeholder="Horas" value={mech.hoursWorked} onChange={(e) => setMech({ ...mech, hoursWorked: e.target.value })} />
                <button className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">Asignar</button>
              </form>
            )}
          </div>

          <div className="space-y-2">
            <h3 className="font-semibold text-gray-900 dark:text-white">Cobros y costos adicionales</h3>
            <ul className="list-disc pl-5 text-gray-700 dark:text-gray-300">
              {detail.charges.map((c) => (
                <li key={c.id}>
                  {c.kind === 'INCOME' ? 'Cobro' : 'Costo'}: {c.concept} - {c.amount}{' '}
                  {(hasPermission('ORDER_WORK') || hasPermission('ORDER_CREATE')) && (
                    <button className="text-red-600" onClick={() => void run(() => workOrdersApi.removeCharge(detail.order.id, c.id))}>×</button>
                  )}
                </li>
              ))}
            </ul>
            {(hasPermission('ORDER_WORK') || hasPermission('ORDER_CREATE')) && (
              <form className="flex gap-2" onSubmit={(e) => {
                e.preventDefault();
                void run(async () => {
                  const d = await workOrdersApi.addCharge(detail.order.id, { kind: charge.kind, concept: charge.concept, amount: Number(charge.amount) });
                  setCharge({ kind: 'INCOME', concept: '', amount: '' });
                  return d;
                });
              }}>
                <select className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" value={charge.kind} onChange={(e) => setCharge({ ...charge, kind: e.target.value as 'INCOME' | 'COST' })}>
                  <option value="INCOME">Cobro adicional</option>
                  <option value="COST">Costo adicional</option>
                </select>
                <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Concepto" required value={charge.concept} onChange={(e) => setCharge({ ...charge, concept: e.target.value })} />
                <input className="border rounded px-3 py-2 w-32 dark:bg-gray-800 dark:border-gray-600 dark:text-white" type="number" min="0" required placeholder="Monto" value={charge.amount} onChange={(e) => setCharge({ ...charge, amount: e.target.value })} />
                <button className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">Agregar</button>
              </form>
            )}
          </div>

          {payView && (
            <div className="space-y-2">
              <h3 className="font-semibold text-gray-900 dark:text-white">Pagos</h3>
              <p className="text-gray-900 dark:text-gray-100">
                Total: {payView.totalBilled} · Pagado: {payView.paid} · Saldo: {payView.balance}
              </p>
              <ul className="list-disc pl-5 text-gray-700 dark:text-gray-300">
                {payView.payments.map((p) => (
                  <li key={p.id}>{p.methodName} - {p.amount} {p.reference ?? ''}</li>
                ))}
              </ul>
              {hasPermission('PAYMENT_CREATE') && detail.order.status !== 'CANCELLED' && payView.balance > 0 && (
                <form className="flex gap-2" onSubmit={(e) => {
                  e.preventDefault();
                  setError('');
                  financeApi.pay(detail.order.id, { methodId: Number(payForm.methodId), amount: Number(payForm.amount), reference: payForm.reference || undefined })
                    .then((v) => { setPayView(v); setDetail((current) => current && current.order.id === detail.order.id ? { ...current, paidTotal: v.paid } : current); setPayForm({ methodId: '', amount: '', reference: '' }); return load(); })
                    .catch((err) => setError(msg(err)));
                }}>
                  <select className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" required value={payForm.methodId} onChange={(e) => setPayForm({ ...payForm, methodId: e.target.value })}>
                    <option value="">Medio de pago…</option>
                    {payMethods.map((m) => <option key={m.id} value={m.id}>{m.name}</option>)}
                  </select>
                  <input className="border rounded px-3 py-2 w-32 dark:bg-gray-800 dark:border-gray-600 dark:text-white" type="number" min="1" required placeholder="Monto" value={payForm.amount} onChange={(e) => setPayForm({ ...payForm, amount: e.target.value })} />
                  <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Referencia" value={payForm.reference} onChange={(e) => setPayForm({ ...payForm, reference: e.target.value })} />
                  <button className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">Registrar pago</button>
                </form>
              )}
            </div>
          )}

          <div className="space-y-2">
            <h3 className="font-semibold text-gray-900 dark:text-white">Adjuntos</h3>
            <ul className="list-disc pl-5 text-gray-700 dark:text-gray-300">
              {attachments.map((a) => (
                <li key={a.id}>
                  <button className="text-blue-600 underline" onClick={() => void workOrdersApi.openBlob(`/work-orders/${detail.order.id}/attachments/${a.id}/content`).catch((e) => setError(msg(e)))}>
                    {a.fileName}
                  </button>{' '}{a.stage ?? ''}
                  {hasPermission('ORDER_WORK') && (
                    <button className="text-red-600 ml-2" onClick={() => void workOrdersApi.deleteAttachment(detail.order.id, a.id).then(() => workOrdersApi.attachments(detail.order.id).then(setAttachments)).catch((e) => setError(msg(e)))}>×</button>
                  )}
                </li>
              ))}
            </ul>
            {hasPermission('ORDER_WORK') && (
              <div className="flex gap-2">
                <select className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" value={stage} onChange={(e) => setStage(e.target.value)}>
                  <option value="">Etapa…</option>
                  <option value="BEFORE">Antes</option>
                  <option value="DURING">Durante</option>
                  <option value="AFTER">Después</option>
                </select>
                <input type="file" accept="image/jpeg,image/png,image/webp,application/pdf" onChange={(e) => {
                  const file = e.target.files?.[0];
                  if (!file) return;
                  workOrdersApi.upload(detail.order.id, file, stage)
                    .then(() => workOrdersApi.attachments(detail.order.id).then(setAttachments))
                    .catch((err) => setError(msg(err)));
                  e.target.value = '';
                }} />
              </div>
            )}
          </div>
        </section>
      )}
    </div>
  );
};