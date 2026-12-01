import React, { useCallback, useEffect, useState } from 'react';
import axios from 'axios';
import { CatalogItem, Customer, Vehicle, customersApi, vehicleCatalogApi, vehiclesApi } from '../../api/domain';
import { usePermissions } from '../../hooks/usePermissions';

const msg = (e: unknown) => (axios.isAxiosError(e) ? (e.response?.data?.message ?? e.message) : String(e));

export const VehiclesPage: React.FC = () => {
  const [items, setItems] = useState<Vehicle[]>([]);
  const [customers, setCustomers] = useState<Customer[]>([]);
  const [q, setQ] = useState('');
  const [error, setError] = useState('');
  const [form, setForm] = useState({ customerId: '', plate: '', brand: '', model: '', year: '', mileage: '' });
  const [brands, setBrands] = useState<CatalogItem[]>([]);
  const [models, setModels] = useState<CatalogItem[]>([]);
  const { hasPermission } = usePermissions();

  useEffect(() => {
    vehicleCatalogApi.brands().then(setBrands).catch((e) => setError(msg(e)));
  }, []);

  useEffect(() => {
    const brand = brands.find((b) => b.name === form.brand);
    if (!brand) { setModels([]); return; }
    vehicleCatalogApi.models(brand.id).then(setModels).catch((e) => setError(msg(e)));
  }, [form.brand, brands]);

  const load = useCallback(async () => {
    try {
      setItems((await vehiclesApi.list(q)).content);
    } catch (e) {
      setError(msg(e));
    }
  }, [q]);

  useEffect(() => { void load(); }, [load]);
  useEffect(() => {
    if (hasPermission('CUSTOMER_READ')) customersApi.list().then((p) => setCustomers(p.content)).catch(() => undefined);
  }, [hasPermission]);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    try {
      await vehiclesApi.create({
        customerId: Number(form.customerId),
        plate: form.plate,
        brand: form.brand,
        model: form.model,
        year: form.year ? Number(form.year) : undefined,
        mileage: form.mileage ? Number(form.mileage) : 0,
      });
      setForm({ customerId: '', plate: '', brand: '', model: '', year: '', mileage: '' });
      await load();
    } catch (err) {
      setError(msg(err));
    }
  };

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900 dark:text-white">Vehículos</h1>
      {error && <p className="text-red-600">{error}</p>}
      <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Buscar por patente, marca o modelo" value={q} onChange={(e) => setQ(e.target.value)} />
      {hasPermission('VEHICLE_WRITE') && (
        <form onSubmit={submit} className="flex flex-wrap gap-2">
          <select className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" required value={form.customerId} onChange={(e) => setForm({ ...form, customerId: e.target.value })}>
            <option value="">Cliente…</option>
            {customers.map((c) => <option key={c.id} value={c.id}>{c.rut} - {c.firstName} {c.lastName}</option>)}
          </select>
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Patente" required value={form.plate} onChange={(e) => setForm({ ...form, plate: e.target.value })} />
          <select className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" required value={form.brand} onChange={(e) => setForm({ ...form, brand: e.target.value, model: '' })}>
            <option value="">Marca…</option>
            {brands.map((b) => <option key={b.id} value={b.name}>{b.name}</option>)}
          </select>
          <select className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" required disabled={!form.brand} value={form.model} onChange={(e) => setForm({ ...form, model: e.target.value })}>
            <option value="">Modelo…</option>
            {models.map((m) => <option key={m.id} value={m.name}>{m.name}</option>)}
          </select>
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Año" type="number" value={form.year} onChange={(e) => setForm({ ...form, year: e.target.value })} />
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Km" type="number" value={form.mileage} onChange={(e) => setForm({ ...form, mileage: e.target.value })} />
          <button className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">Agregar</button>
        </form>
      )}
      <table className="w-full">
        <thead><tr><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Patente</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Vehículo</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Año</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Km</th></tr></thead>
        <tbody>
          {items.map((v) => (
            <tr key={v.id} className="border-t dark:border-gray-700">
              <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{v.plate}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{v.brand} {v.model}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{v.year}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{v.mileage}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
};