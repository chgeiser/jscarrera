import React, { useCallback, useEffect, useState } from 'react';
import axios from 'axios';
import { mechanicsApi } from '../../api/domain';
import { api } from '../../api/client';
import { usePermissions } from '../../hooks/usePermissions';

const msg = (e: unknown) => (axios.isAxiosError(e) ? (e.response?.data?.message ?? e.message) : String(e));

interface MechanicResponse {
  id: number; userId: number | null; rut: string; fullName: string;
  phone: string | null; email: string | null; specialty: string | null;
  hiredAt: string | null; hourlyCost: number | null; commissionPct: number | null; active: boolean;
}

interface MechanicForm {
  rut: string; fullName: string; specialty: string | null; hourlyCost: string; commissionPct: string;
}
type MechanicRequest = Omit<MechanicResponse, 'id' | 'active'>;
const emptyForm: MechanicForm = { rut: '', fullName: '', specialty: '', hourlyCost: '', commissionPct: '' };

export const MechanicsPage: React.FC = () => {
  const [items, setItems] = useState<MechanicResponse[]>([]);
  const [error, setError] = useState('');
  const [form, setForm] = useState<MechanicForm>(emptyForm);
  const [editing, setEditing] = useState<MechanicResponse | null>(null);
  const [saving, setSaving] = useState(false);
  const { hasPermission } = usePermissions();

  const load = useCallback(async () => {
    try {
      setItems((await api.get<MechanicResponse[]>('/mechanics', { params: { activeOnly: false } })).data);
    } catch (e) {
      setError(msg(e));
    }
  }, []);

  useEffect(() => { void load(); }, [load]);

  const submit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setSaving(true);
    try {
      if (editing) {
        const request: MechanicRequest = {
          rut: form.rut, fullName: form.fullName, specialty: form.specialty,
          phone: editing.phone, email: editing.email, hiredAt: editing.hiredAt, userId: editing.userId,
          hourlyCost: form.hourlyCost === String(editing.hourlyCost ?? '') ? editing.hourlyCost : Number(form.hourlyCost || 0),
          commissionPct: form.commissionPct === String(editing.commissionPct ?? '') ? editing.commissionPct : Number(form.commissionPct || 0),
        };
        await api.put<MechanicResponse>(`/mechanics/${editing.id}`, request);
      } else {
        await mechanicsApi.create({
          rut: form.rut, fullName: form.fullName, specialty: form.specialty || undefined,
          hourlyCost: Number(form.hourlyCost || 0), commissionPct: Number(form.commissionPct || 0),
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

  const deactivate = async (mechanic: MechanicResponse) => {
    if (!window.confirm(`¿Desactivar a ${mechanic.fullName}? Se conservará su historial.`)) return;
    setError('');
    setSaving(true);
    try {
      await api.patch<MechanicResponse>(`/mechanics/${mechanic.id}/active`, null, { params: { value: false } });
      if (editing?.id === mechanic.id) {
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
      <h1 className="text-2xl font-bold text-gray-900 dark:text-white">Mecánicos</h1>
      {error && <p role="alert" className="text-red-600">{error}</p>}
      {hasPermission('MECHANIC_MANAGE') && <form onSubmit={submit} className="flex flex-wrap gap-2">
        <input aria-label="RUT" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="RUT" required value={form.rut} onChange={(e) => setForm({ ...form, rut: e.target.value })} />
        <input aria-label="Nombre completo" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Nombre completo" required value={form.fullName} onChange={(e) => setForm({ ...form, fullName: e.target.value })} />
        <input aria-label="Especialidad" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Especialidad" value={form.specialty ?? ''} onChange={(e) => setForm({ ...form, specialty: e.target.value })} />
        <input aria-label="Costo/hora" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Costo/hora" type="number" min="0" step="any" value={form.hourlyCost} onChange={(e) => setForm({ ...form, hourlyCost: e.target.value })} />
        <input aria-label="Comisión %" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Comisión %" type="number" min="0" max="100" step="any" value={form.commissionPct} onChange={(e) => setForm({ ...form, commissionPct: e.target.value })} />
        <button disabled={saving} className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">{editing ? 'Guardar' : 'Agregar'}</button>
        {editing && <button className="px-4 py-2 text-gray-900 dark:text-gray-100" type="button" disabled={saving} onClick={() => { setEditing(null); setForm(emptyForm); setError(''); }}>Cancelar</button>}
      </form>}
      <table className="w-full">
        <thead><tr><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">RUT</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Nombre</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Especialidad</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Comisión</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Estado</th>{hasPermission('MECHANIC_MANAGE') && <th>Acciones</th>}</tr></thead>
        <tbody>
          {items.map((m) => (
            <tr key={m.id} className="border-t dark:border-gray-700">
              <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{m.rut}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{m.fullName}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{m.specialty}</td>
              <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{m.commissionPct}%</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{m.active ? 'Activo' : 'Inactivo'}</td>
              {hasPermission('MECHANIC_MANAGE') && <td className="px-4 py-2">
                <button className="px-2 py-2 text-blue-700 dark:text-blue-300" type="button" disabled={saving} aria-label={`Editar ${m.fullName}`} onClick={() => { setEditing(m); setForm({ rut: m.rut, fullName: m.fullName, specialty: m.specialty, hourlyCost: String(m.hourlyCost ?? ''), commissionPct: String(m.commissionPct ?? '') }); setError(''); }}>Editar</button>{' '}
                {m.active && <button className="px-2 py-2 text-red-700 dark:text-red-300" type="button" disabled={saving} aria-label={`Desactivar ${m.fullName}`} onClick={() => void deactivate(m)}>Desactivar</button>}
              </td>}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
};