import React, { useCallback, useEffect, useState } from 'react';
import axios from 'axios';
import { Mechanic, mechanicsApi } from '../../api/domain';

const msg = (e: unknown) => (axios.isAxiosError(e) ? (e.response?.data?.message ?? e.message) : String(e));

export const MechanicsPage: React.FC = () => {
  const [items, setItems] = useState<Mechanic[]>([]);
  const [error, setError] = useState('');
  const [form, setForm] = useState({ rut: '', fullName: '', specialty: '', hourlyCost: '', commissionPct: '' });

  const load = useCallback(async () => {
    try {
      setItems(await mechanicsApi.list(false));
    } catch (e) {
      setError(msg(e));
    }
  }, []);

  useEffect(() => { void load(); }, [load]);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    try {
      await mechanicsApi.create({
        rut: form.rut, fullName: form.fullName, specialty: form.specialty || undefined,
        hourlyCost: Number(form.hourlyCost || 0), commissionPct: Number(form.commissionPct || 0),
      });
      setForm({ rut: '', fullName: '', specialty: '', hourlyCost: '', commissionPct: '' });
      await load();
    } catch (err) {
      setError(msg(err));
    }
  };

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900 dark:text-white">Mecánicos</h1>
      {error && <p className="text-red-600">{error}</p>}
      <form onSubmit={submit} className="flex flex-wrap gap-2">
        <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="RUT" required value={form.rut} onChange={(e) => setForm({ ...form, rut: e.target.value })} />
        <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Nombre completo" required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
        <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Especialidad" value={form.specialty} onChange={(e) => setForm({ ...form, specialty: e.target.value })} />
        <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Costo/hora" type="number" min="0" value={form.hourlyCost} onChange={(e) => setForm({ ...form, hourlyCost: e.target.value })} />
        <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Comisión %" type="number" min="0" max="100" value={form.commissionPct} onChange={(e) => setForm({ ...form, commissionPct: e.target.value })} />
        <button className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">Agregar</button>
      </form>
      <table className="w-full">
        <thead><tr><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">RUT</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Nombre</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Especialidad</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Comisión</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Estado</th></tr></thead>
        <tbody>
          {items.map((m) => (
            <tr key={m.id} className="border-t dark:border-gray-700">
              <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{m.rut}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{m.fullName}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{m.specialty}</td>
              <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{m.commissionPct}%</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{m.active ? 'Activo' : 'Inactivo'}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
};