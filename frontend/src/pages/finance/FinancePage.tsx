import React, { useCallback, useEffect, useState } from 'react';
import axios from 'axios';
import { Expense, ExpenseCategory, FinanceSummary, financeApi } from '../../api/domain';
import { usePermissions } from '../../hooks/usePermissions';

const msg = (e: unknown) => (axios.isAxiosError(e) ? (e.response?.data?.message ?? e.message) : String(e));
const money = (n: number) => n.toLocaleString('es-CL', { style: 'currency', currency: 'CLP', maximumFractionDigits: 0 });
const inp = 'border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white';
const CATEGORIES: Record<ExpenseCategory, string> = {
  RENT: 'Arriendo', ELECTRICITY: 'Electricidad', WATER: 'Agua', TOOLS: 'Herramientas',
  SUPPLIES: 'Insumos', SALARIES: 'Sueldos', OTHER: 'Otros',
};

export const FinancePage: React.FC = () => {
  const { hasPermission } = usePermissions();
  const today = new Date().toISOString().slice(0, 10);
  const [from, setFrom] = useState(today.slice(0, 8) + '01');
  const [to, setTo] = useState(today);
  const [summary, setSummary] = useState<FinanceSummary | null>(null);
  const [expenses, setExpenses] = useState<Expense[]>([]);
  const [error, setError] = useState('');
  const [form, setForm] = useState({ category: 'OTHER' as ExpenseCategory, description: '', amount: '', expenseDate: today });

  const load = useCallback(async () => {
    setError('');
    try {
      if (hasPermission('FINANCE_READ')) setSummary(await financeApi.summary(from, to));
      setExpenses(await financeApi.expenses(from, to));
    } catch (e) {
      setError(msg(e));
    }
  }, [from, to, hasPermission]);

  useEffect(() => { void load(); }, [load]);

  const addExpense = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await financeApi.createExpense({
        category: form.category, description: form.description || undefined,
        amount: Number(form.amount), expenseDate: form.expenseDate,
      });
      setForm({ ...form, description: '', amount: '' });
      await load();
    } catch (err) {
      setError(msg(err));
    }
  };

  const cards: [string, number][] = summary ? [
    ['Ingresos (órdenes entregadas)', summary.revenue],
    ['Costos de órdenes', summary.orderCosts],
    ['Utilidad bruta', summary.grossProfit],
    ['Gastos operacionales', summary.operatingExpenses],
    ['Utilidad neta', summary.netProfit],
    ['Caja recibida', summary.cashReceived],
    ['Por cobrar', summary.receivables],
  ] : [];

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900 dark:text-white">Finanzas</h1>
      {error && <p className="text-red-600">{error}</p>}
      <div className="flex gap-2 items-center text-gray-900 dark:text-gray-100">
        <input className={inp} type="date" value={from} onChange={(e) => setFrom(e.target.value)} />
        <span>a</span>
        <input className={inp} type="date" value={to} onChange={(e) => setTo(e.target.value)} />
      </div>
      {summary && (
        <div className="grid grid-cols-2 md:grid-cols-4 gap-3">
          {cards.map(([label, value]) => (
            <div key={label} className="border rounded p-3 dark:border-gray-700">
              <div className="text-sm text-gray-600 dark:text-gray-400">{label}</div>
              <div className="text-lg font-semibold text-gray-900 dark:text-white">{money(value)}</div>
            </div>
          ))}
        </div>
      )}
      <h2 className="text-xl font-semibold text-gray-900 dark:text-white">Gastos</h2>
      {hasPermission('EXPENSE_MANAGE') && (
        <form onSubmit={addExpense} className="flex flex-wrap gap-2">
          <select className={inp} value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value as ExpenseCategory })}>
            {Object.entries(CATEGORIES).map(([k, v]) => <option key={k} value={k}>{v}</option>)}
          </select>
          <input className={inp} placeholder="Descripción" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
          <input className={inp} type="number" min="1" required placeholder="Monto" value={form.amount} onChange={(e) => setForm({ ...form, amount: e.target.value })} />
          <input className={inp} type="date" value={form.expenseDate} onChange={(e) => setForm({ ...form, expenseDate: e.target.value })} />
          <button className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">Registrar gasto</button>
        </form>
      )}
      <table className="w-full">
        <tbody>
          {expenses.map((x) => (
            <tr key={x.id} className="border-t dark:border-gray-700 text-gray-900 dark:text-gray-100">
              <td className="px-4 py-2 text-left">{x.expenseDate}</td>
              <td className="px-4 py-2 text-left">{CATEGORIES[x.category]}</td>
              <td className="px-4 py-2 text-left">{x.description}</td>
              <td className="px-4 py-2 text-left">{money(x.amount)}</td>
              <td className="px-4 py-2 text-left">
                {hasPermission('EXPENSE_MANAGE') && (
                  <button className="text-red-600" onClick={() => void financeApi.deleteExpense(x.id).then(load).catch((e) => setError(msg(e)))}>×</button>
                )}
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
};
