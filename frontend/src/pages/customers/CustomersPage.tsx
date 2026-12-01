import React, { useCallback, useEffect, useState } from 'react';
import axios from 'axios';
import { Customer, customersApi } from '../../api/domain';
import { usePermissions } from '../../hooks/usePermissions';

const msg = (e: unknown) => (axios.isAxiosError(e) ? (e.response?.data?.message ?? e.message) : String(e));

export const CustomersPage: React.FC = () => {
  const [items, setItems] = useState<Customer[]>([]);
  const [q, setQ] = useState('');
  const [error, setError] = useState('');
  const [form, setForm] = useState({ rut: '', firstName: '', lastName: '', phone: '', email: '' });
  const { hasPermission } = usePermissions();

  const load = useCallback(async () => {
    try {
      setItems((await customersApi.list(q)).content);
    } catch (e) {
      setError(msg(e));
    }
  }, [q]);

  useEffect(() => { void load(); }, [load]);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    try {
      await customersApi.create(form);
      setForm({ rut: '', firstName: '', lastName: '', phone: '', email: '' });
      await load();
    } catch (err) {
      setError(msg(err));
    }
  };

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900 dark:text-white">Clientes</h1>
      {error && <p className="text-red-600">{error}</p>}
      <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Buscar por RUT, nombre o teléfono" value={q} onChange={(e) => setQ(e.target.value)} />
      {hasPermission('CUSTOMER_WRITE') && (
        <form onSubmit={submit} className="flex flex-wrap gap-2">
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="RUT" required value={form.rut} onChange={(e) => setForm({ ...form, rut: e.target.value })} />
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Nombre" required value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} />
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Apellido" value={form.lastName} onChange={(e) => setForm({ ...form, lastName: e.target.value })} />
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Teléfono" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Email" type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
          <button className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">Agregar</button>
        </form>
      )}
      <table className="w-full">
        <thead><tr><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">RUT</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Nombre</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Teléfono</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Email</th></tr></thead>
        <tbody>
          {items.map((c) => (
            <tr key={c.id} className="border-t dark:border-gray-700">
              <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{c.rut}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{c.firstName} {c.lastName}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{c.phone}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{c.email}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
};