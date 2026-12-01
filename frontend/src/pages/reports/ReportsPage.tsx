import React, { useCallback, useEffect, useState } from 'react';
import axios from 'axios';
import { ReportTable, ReportType, reportsApi } from '../../api/domain';
import { usePermissions } from '../../hooks/usePermissions';

const msg = (e: unknown) => (axios.isAxiosError(e) ? (e.response?.data?.message ?? e.message) : String(e));
const inp = 'border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white';
const TYPES: { value: ReportType; label: string; financial: boolean }[] = [
  { value: 'ORDERS', label: 'Órdenes', financial: false },
  { value: 'PROFITABILITY', label: 'Rentabilidad', financial: true },
  { value: 'MECHANICS', label: 'Mecánicos', financial: false },
  { value: 'INVENTORY', label: 'Inventario', financial: false },
  { value: 'EXPENSES', label: 'Gastos', financial: true },
];

const cell = (v: string | number | null) =>
  typeof v === 'number' ? v.toLocaleString('es-CL') : (v ?? '');

export const ReportsPage: React.FC = () => {
  const { hasPermission } = usePermissions();
  const types = TYPES.filter((t) => !t.financial || hasPermission('FINANCE_READ'));
  const today = new Date().toISOString().slice(0, 10);
  const [type, setType] = useState<ReportType>('ORDERS');
  const [from, setFrom] = useState(today.slice(0, 8) + '01');
  const [to, setTo] = useState(today);
  const [table, setTable] = useState<ReportTable | null>(null);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setError('');
    try {
      setTable(await reportsApi.table(type, from, to));
    } catch (e) {
      setTable(null);
      setError(msg(e));
    }
  }, [type, from, to]);

  useEffect(() => { void load(); }, [load]);

  const download = async (format: 'xlsx' | 'pdf') => {
    try {
      await reportsApi.download(type, format, from, to);
    } catch (e) {
      setError(msg(e));
    }
  };

  return (
    <div className="space-y-4">
      <h1 className="text-2xl font-bold text-gray-900 dark:text-white">Reportes</h1>
      <div className="flex flex-wrap gap-2 items-center">
        <select className={inp} value={type} onChange={(e) => setType(e.target.value as ReportType)}>
          {types.map((t) => <option key={t.value} value={t.value}>{t.label}</option>)}
        </select>
        <input type="date" className={inp} value={from} onChange={(e) => setFrom(e.target.value)} />
        <input type="date" className={inp} value={to} onChange={(e) => setTo(e.target.value)} />
        <button className="px-3 py-2 rounded bg-green-600 text-white" onClick={() => void download('xlsx')}>Excel</button>
        <button className="px-3 py-2 rounded bg-red-600 text-white" onClick={() => void download('pdf')}>PDF</button>
      </div>
      {error && <div className="text-red-600">{error}</div>}
      {table && (
        <div className="overflow-x-auto bg-white dark:bg-gray-800 rounded-lg shadow">
          <div className="p-3 font-semibold text-gray-900 dark:text-white">
            {table.title} <span className="text-sm font-normal text-gray-500">{table.subtitle}</span>
          </div>
          <table className="w-full text-sm text-gray-800 dark:text-gray-200">
            <thead className="bg-gray-100 dark:bg-gray-700">
              <tr>{table.headers.map((h) => <th key={h} className="px-3 py-2 text-left">{h}</th>)}</tr>
            </thead>
            <tbody>
              {table.rows.map((r, i) => (
                <tr key={i} className="border-t dark:border-gray-700">
                  {r.map((v, j) => <td key={j} className="px-3 py-2">{cell(v)}</td>)}
                </tr>
              ))}
              {table.rows.length === 0 && (
                <tr><td className="px-3 py-4 text-gray-500" colSpan={table.headers.length}>Sin datos en el período</td></tr>
              )}
              {table.totals && (
                <tr className="border-t-2 font-bold dark:border-gray-600">
                  {table.totals.map((v, j) => <td key={j} className="px-3 py-2">{cell(v)}</td>)}
                </tr>
              )}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
};
