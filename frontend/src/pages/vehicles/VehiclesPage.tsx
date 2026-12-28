import React, { useCallback, useEffect, useState } from 'react';
import axios from 'axios';
import { CatalogItem, Customer, Vehicle, customersApi, vehicleCatalogApi, vehiclesApi } from '../../api/domain';
import { usePermissions } from '../../hooks/usePermissions';

const msg = (e: unknown) => (axios.isAxiosError(e) ? (e.response?.data?.message ?? e.message) : String(e));

const emptyForm = {
  customerId: '', plate: '', brand: '', model: '', year: '', mileage: '',
  displacement: '', color: '', fuel: '', engineNumber: '', vin: '',
};

export const VehiclesPage: React.FC = () => {
  const [items, setItems] = useState<Vehicle[]>([]);
  const [customers, setCustomers] = useState<Customer[]>([]);
  const [q, setQ] = useState('');
  const [error, setError] = useState('');
  const [form, setForm] = useState(emptyForm);
  const [editing, setEditing] = useState<Vehicle | null>(null);
  const [saving, setSaving] = useState(false);
  const [brands, setBrands] = useState<CatalogItem[]>([]);
  const [models, setModels] = useState<CatalogItem[]>([]);
  const { hasPermission } = usePermissions();
  const canReadCustomers = hasPermission('CUSTOMER_READ');

  useEffect(() => {
    vehicleCatalogApi.brands().then(setBrands).catch((e) => setError(msg(e)));
  }, []);

  useEffect(() => {
    let cancelled = false;
    setModels([]);
    const brand = brands.find((b) => b.name === form.brand);
    if (brand) {
      vehicleCatalogApi.models(brand.id)
        .then((items) => { if (!cancelled) setModels(items); })
        .catch((e) => { if (!cancelled) setError(msg(e)); });
    }
    return () => { cancelled = true; };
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
    if (canReadCustomers) customersApi.list().then((p) => setCustomers(p.content)).catch((e) => setError(msg(e)));
  }, [canReadCustomers]);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (saving) return;
    setError('');
    setSaving(true);
    try {
      const body = {
        ...(editing ?? {}),
        customerId: Number(form.customerId),
        plate: form.plate,
        brand: form.brand,
        model: form.model,
        year: form.year ? Number(form.year) : undefined,
        mileage: form.mileage ? Number(form.mileage) : 0,
        displacement: form.displacement.trim() || undefined,
        color: form.color.trim() || undefined,
        fuel: form.fuel.trim() || undefined,
        engineNumber: form.engineNumber.trim() || undefined,
        vin: form.vin.trim() || undefined,
      };
      if (editing) await vehiclesApi.update(editing.id, body);
      else await vehiclesApi.create(body);
      setForm(emptyForm);
      setEditing(null);
      await load();
    } catch (err) {
      setError(msg(err));
    } finally {
      setSaving(false);
    }
  };

  const edit = (v: Vehicle) => {
    setError('');
    setEditing(v);
    setForm({
      customerId: String(v.customerId), plate: v.plate, brand: v.brand, model: v.model,
      year: v.year == null ? '' : String(v.year), mileage: String(v.mileage),
      displacement: v.displacement ?? '', color: v.color ?? '', fuel: v.fuel ?? '',
      engineNumber: v.engineNumber ?? '', vin: v.vin ?? '',
    });
  };

  const deactivate = async (v: Vehicle) => {
    if (!window.confirm(`¿Desactivar el vehículo ${v.plate}? Se conservará su historial.`)) return;
    setError('');
    setSaving(true);
    try {
      await vehiclesApi.setActive(v.id, false);
      if (editing?.id === v.id) { setEditing(null); setForm(emptyForm); }
      await load();
    } catch (e) {
      setError(msg(e));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900 dark:text-white">Vehículos</h1>
      {error && <p className="text-red-600">{error}</p>}
      <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Buscar por patente, marca o modelo" value={q} onChange={(e) => setQ(e.target.value)} />
      {hasPermission('VEHICLE_WRITE') && (
        <form onSubmit={submit}>
          <fieldset disabled={saving} className="flex flex-wrap gap-2 border-0 p-0">
          <select className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" required value={form.customerId} onChange={(e) => setForm({ ...form, customerId: e.target.value })}>
            <option value="">Cliente…</option>
            {editing && !customers.some((c) => c.id === editing.customerId) && <option value={editing.customerId}>Cliente #{editing.customerId}</option>}
            {customers.map((c) => <option key={c.id} value={c.id}>{c.rut} - {c.firstName} {c.lastName}</option>)}
          </select>
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Patente" required value={form.plate} onChange={(e) => setForm({ ...form, plate: e.target.value })} />
          <select className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" required value={form.brand} onChange={(e) => setForm({ ...form, brand: e.target.value, model: '' })}>
            <option value="">Marca…</option>
            {editing && form.brand === editing.brand && !brands.some((b) => b.name === editing.brand) && <option value={editing.brand}>{editing.brand}</option>}
            {brands.map((b) => <option key={b.id} value={b.name}>{b.name}</option>)}
          </select>
          <select className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" required disabled={!form.brand} value={form.model} onChange={(e) => setForm({ ...form, model: e.target.value })}>
            <option value="">Modelo…</option>
            {editing && form.brand === editing.brand && form.model === editing.model && !models.some((m) => m.name === editing.model) && <option value={editing.model}>{editing.model}</option>}
            {models.map((m) => <option key={m.id} value={m.name}>{m.name}</option>)}
          </select>
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Año" type="number" value={form.year} onChange={(e) => setForm({ ...form, year: e.target.value })} />
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Km" type="number" value={form.mileage} onChange={(e) => setForm({ ...form, mileage: e.target.value })} />
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" aria-label="Cilindrada" placeholder="Cilindrada" maxLength={20} value={form.displacement} onChange={(e) => setForm({ ...form, displacement: e.target.value })} />
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" aria-label="Color" placeholder="Color" maxLength={40} value={form.color} onChange={(e) => setForm({ ...form, color: e.target.value })} />
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" aria-label="Combustible" placeholder="Combustible" maxLength={30} value={form.fuel} onChange={(e) => setForm({ ...form, fuel: e.target.value })} />
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" aria-label="Nro. Motor" placeholder="Nro. Motor" maxLength={40} value={form.engineNumber} onChange={(e) => setForm({ ...form, engineNumber: e.target.value })} />
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" aria-label="Nro. Chasis" placeholder="Nro. Chasis" maxLength={25} value={form.vin} onChange={(e) => setForm({ ...form, vin: e.target.value })} />
          <button className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">{editing ? 'Guardar cambios' : 'Agregar'}</button>
          {editing && <button className="border rounded px-4 py-2" type="button" onClick={() => { setEditing(null); setForm(emptyForm); }}>Cancelar edición</button>}
          </fieldset>
        </form>
      )}
      <div className="overflow-x-auto">
      <table className="w-full">
        <thead><tr><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Patente</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Vehículo</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Año</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Km</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Cilindrada</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Color</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Combustible</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Nro. Motor</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Nro. Chasis</th>{hasPermission('VEHICLE_WRITE') && <th className="px-4 py-2 text-left">Acciones</th>}</tr></thead>
        <tbody>
          {items.map((v) => (
            <tr key={v.id} className="border-t dark:border-gray-700">
              <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{v.plate}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{v.brand} {v.model}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{v.year}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{v.mileage}</td>
              <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{v.displacement}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{v.color}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{v.fuel}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{v.engineNumber}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{v.vin}</td>
              {hasPermission('VEHICLE_WRITE') && <td className="px-4 py-2 whitespace-nowrap"><button type="button" disabled={saving} className="border rounded px-3 py-2 mr-2" onClick={() => edit(v)} aria-label={`Editar ${v.plate}`}>Editar</button><button type="button" disabled={saving} className="border rounded px-3 py-2" onClick={() => void deactivate(v)} aria-label={`Desactivar ${v.plate}`}>Desactivar</button></td>}
            </tr>
          ))}
        </tbody>
      </table>
      </div>
    </div>
  );
};