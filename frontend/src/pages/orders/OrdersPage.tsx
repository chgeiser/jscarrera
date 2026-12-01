import React, { useCallback, useEffect, useState } from 'react';
import axios from 'axios';
import {
  Attachment, CatalogService, Customer, Mechanic, PaymentMethod, PaymentsView, SparePart, Vehicle, WorkOrderDetail, WorkOrderSummary,
  catalogApi, customersApi, financeApi, mechanicsApi, vehiclesApi, workOrdersApi,
} from '../../api/domain';
import { usePermissions } from '../../hooks/usePermissions';

const msg = (e: unknown) => (axios.isAxiosError(e) ? (e.response?.data?.message ?? e.message) : String(e));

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
  const { hasPermission } = usePermissions();

  const load = useCallback(async () => {
    try {
      setOrders((await workOrdersApi.list()).content);
    } catch (e) {
      setError(msg(e));
    }
  }, []);

  useEffect(() => { void load(); }, [load]);
  useEffect(() => {
    if (hasPermission('CUSTOMER_READ')) customersApi.list().then((p) => setCustomers(p.content)).catch(() => undefined);
  }, [hasPermission]);
  useEffect(() => {
    catalogApi.services().then((p) => setServices(p.content)).catch(() => undefined);
    catalogApi.parts().then((p) => setPartsCatalog(p.content)).catch(() => undefined);
    mechanicsApi.list().then(setMechanics).catch(() => undefined);
  }, []);
  useEffect(() => {
    if (detail) workOrdersApi.attachments(detail.order.id).then(setAttachments).catch(() => setAttachments([]));
  }, [detail?.order.id]);
  useEffect(() => {
    if (!detail || !(hasPermission('PAYMENT_CREATE') || hasPermission('FINANCE_READ'))) {
      setPayView(null);
      return;
    }
    financeApi.payments(detail.order.id).then(setPayView).catch(() => setPayView(null));
  }, [detail?.order.id, detail?.order.totalBilled, hasPermission]);
  useEffect(() => {
    if (hasPermission('PAYMENT_CREATE')) financeApi.methods().then(setPayMethods).catch(() => undefined);
  }, [hasPermission]);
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
      {error && <p className="text-red-600">{error}</p>}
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
              <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100"><button className="text-blue-600 underline" onClick={() => void run(() => workOrdersApi.get(o.id))}>Ver</button></td>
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
          {hasPermission('ORDER_STATUS') && (
            <div className="flex flex-wrap gap-2">
              {detail.nextStatuses.map((s) => (
                <button key={s} className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" onClick={() => void run(() => workOrdersApi.changeStatus(detail.order.id, s))}>{s}</button>
              ))}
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
                    .then((v) => { setPayView(v); setPayForm({ methodId: '', amount: '', reference: '' }); return load(); })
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