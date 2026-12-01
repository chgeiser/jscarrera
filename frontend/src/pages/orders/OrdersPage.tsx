import React, { useCallback, useEffect, useState } from 'react';
import axios from 'axios';
import {
  Customer, Vehicle, WorkOrderDetail, WorkOrderSummary,
  customersApi, vehiclesApi, workOrdersApi,
} from '../../api/domain';
import { usePermissions } from '../../hooks/usePermissions';

const msg = (e: unknown) => (axios.isAxiosError(e) ? (e.response?.data?.message ?? e.message) : String(e));

export const OrdersPage: React.FC = () => {
  const [orders, setOrders] = useState<WorkOrderSummary[]>([]);
  const [detail, setDetail] = useState<WorkOrderDetail | null>(null);
  const [customers, setCustomers] = useState<Customer[]>([]);
  const [vehicles, setVehicles] = useState<Vehicle[]>([]);
  const [form, setForm] = useState({ customerId: '', vehicleId: '', complaint: '' });
  const [item, setItem] = useState({ description: '', laborPrice: '' });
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
        laborPrice: Number(item.laborPrice || 0),
      });
      setItem({ description: '', laborPrice: '' });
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
          <ul className="list-disc pl-5 text-gray-900 dark:text-gray-100">
            {detail.items.map((i) => <li key={i.id}>{i.description} - {i.laborPrice}</li>)}
          </ul>
          {hasPermission('ORDER_WORK') && (
            <form onSubmit={addItem} className="flex gap-2">
              <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Trabajo realizado" required value={item.description} onChange={(e) => setItem({ ...item, description: e.target.value })} />
              <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Precio mano de obra" type="number" min="0" value={item.laborPrice} onChange={(e) => setItem({ ...item, laborPrice: e.target.value })} />
              <button className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">Agregar ítem</button>
            </form>
          )}
        </section>
      )}
    </div>
  );
};