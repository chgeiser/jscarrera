import React, { useCallback, useEffect, useState } from 'react';
import axios from 'axios';
import { Page, customersApi } from '../../api/domain';
import { api } from '../../api/client';
import { usePermissions } from '../../hooks/usePermissions';

const msg = (e: unknown) => (axios.isAxiosError(e) ? (e.response?.data?.message ?? e.message) : String(e));

interface CustomerResponse {
  id: number; rut: string; firstName: string; lastName: string | null;
  businessName: string | null; phone: string | null; email: string | null;
  address: string | null; commune: string | null; city: string | null; notes: string | null;
  active: boolean;
}

type CustomerForm = Pick<CustomerResponse, 'rut' | 'firstName' | 'lastName' | 'phone' | 'email'>;
type CustomerRequest = Omit<CustomerResponse, 'id' | 'active'>;
const emptyForm: CustomerForm = { rut: '', firstName: '', lastName: '', phone: '', email: '' };

export const CustomersPage: React.FC = () => {
  const [items, setItems] = useState<CustomerResponse[]>([]);
  const [q, setQ] = useState('');
  const [error, setError] = useState('');
  const [form, setForm] = useState<CustomerForm>(emptyForm);
  const [editing, setEditing] = useState<CustomerResponse | null>(null);
  const [saving, setSaving] = useState(false);
  const { hasPermission } = usePermissions();

  const load = useCallback(async () => {
    try {
      setItems((await api.get<Page<CustomerResponse>>('/customers', { params: { q, size: 50 } })).data.content);
    } catch (e) {
      setError(msg(e));
    }
  }, [q]);

  useEffect(() => { void load(); }, [load]);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSaving(true);
    try {
      if (editing) {
        const request: CustomerRequest = {
          ...form, businessName: editing.businessName, address: editing.address,
          commune: editing.commune, city: editing.city, notes: editing.notes,
        };
        await api.put<CustomerResponse>(`/customers/${editing.id}`, request);
      } else {
        await customersApi.create({
          rut: form.rut, firstName: form.firstName, lastName: form.lastName ?? '',
          phone: form.phone ?? '', email: form.email ?? '',
        });
      }
      setEditing(null);
      setForm(emptyForm);
      await load();
    } catch (err) {
      setError(msg(err));
    } finally {
      setSaving(false);
    }
  };

  const deactivate = async (customer: CustomerResponse) => {
    if (!window.confirm(`¿Desactivar a ${customer.firstName} ${customer.lastName ?? ''}? Se conservará su historial.`)) return;
    setError('');
    setSaving(true);
    try {
      await api.patch<CustomerResponse>(`/customers/${customer.id}/active`, null, { params: { value: false } });
      if (editing?.id === customer.id) {
        setEditing(null);
        setForm(emptyForm);
      }
      await load();
    } catch (err) {
      setError(msg(err));
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900 dark:text-white">Clientes</h1>
      {error && <p role="alert" className="text-red-600">{error}</p>}
      <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Buscar por RUT, nombre o teléfono" value={q} onChange={(e) => setQ(e.target.value)} />
      {hasPermission('CUSTOMER_WRITE') && (
        <form onSubmit={submit} className="flex flex-wrap gap-2">
          <input aria-label="RUT" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="RUT" required value={form.rut} onChange={(e) => setForm({ ...form, rut: e.target.value })} />
          <input aria-label="Nombre" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Nombre" required value={form.firstName} onChange={(e) => setForm({ ...form, firstName: e.target.value })} />
          <input aria-label="Apellido" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Apellido" value={form.lastName ?? ''} onChange={(e) => setForm({ ...form, lastName: e.target.value })} />
          <input aria-label="Teléfono" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Teléfono" value={form.phone ?? ''} onChange={(e) => setForm({ ...form, phone: e.target.value })} />
          <input aria-label="Email" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Email" type="email" value={form.email ?? ''} onChange={(e) => setForm({ ...form, email: e.target.value })} />
          <button disabled={saving} className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">{editing ? 'Guardar' : 'Agregar'}</button>
          {editing && <button className="px-4 py-2 text-gray-900 dark:text-gray-100" type="button" disabled={saving} onClick={() => { setEditing(null); setForm(emptyForm); setError(''); }}>Cancelar</button>}
        </form>
      )}
      <table className="w-full">
        <thead><tr><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">RUT</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Nombre</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Teléfono</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Email</th>{hasPermission('CUSTOMER_WRITE') && <th>Acciones</th>}</tr></thead>
        <tbody>
          {items.map((c) => (
            <tr key={c.id} className="border-t dark:border-gray-700">
              <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{c.rut}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{c.firstName} {c.lastName}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{c.phone}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{c.email}</td>
              {hasPermission('CUSTOMER_WRITE') && <td className="px-4 py-2">
                <button className="px-2 py-2 text-blue-700 dark:text-blue-300" type="button" disabled={saving} aria-label={`Editar ${c.firstName} ${c.lastName ?? ''}`} onClick={() => { setEditing(c); setForm({ rut: c.rut, firstName: c.firstName, lastName: c.lastName, phone: c.phone, email: c.email }); setError(''); }}>Editar</button>{' '}
                {c.active && <button className="px-2 py-2 text-red-700 dark:text-red-300" type="button" disabled={saving} aria-label={`Desactivar ${c.firstName} ${c.lastName ?? ''}`} onClick={() => void deactivate(c)}>Desactivar</button>}
              </td>}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
};