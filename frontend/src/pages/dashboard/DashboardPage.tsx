import React, { useCallback, useEffect, useState } from 'react';
import axios from 'axios';
import { Dashboard, dashboardApi } from '../../api/domain';
import { usePermissions } from '../../hooks/usePermissions';

const msg = (e: unknown) => (axios.isAxiosError(e) ? (e.response?.data?.message ?? e.message) : String(e));
const money = (n: number) => n.toLocaleString('es-CL', { style: 'currency', currency: 'CLP', maximumFractionDigits: 0 });
const inp = 'border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white';
const card = 'bg-white dark:bg-gray-800 border border-gray-200 dark:border-gray-700 rounded-lg p-5';

const Kpi: React.FC<{ label: string; value: string | number; warn?: boolean }> = ({ label, value, warn }) => (
  <div className={card}>
    <div className="text-sm text-gray-500 dark:text-gray-400">{label}</div>
    <div className={`text-2xl font-bold ${warn ? 'text-red-600' : 'text-gray-900 dark:text-white'}`}>{value}</div>
  </div>
);

export const DashboardPage: React.FC = () => {
  const { hasPermission } = usePermissions();
  const allowed = hasPermission('DASHBOARD_READ');
  const today = new Date().toISOString().slice(0, 10);
  const [from, setFrom] = useState(today.slice(0, 8) + '01');
  const [to, setTo] = useState(today);
  const [data, setData] = useState<Dashboard | null>(null);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    if (!allowed) return;
    setError('');
    try {
      setData(await dashboardApi.get(from, to));
    } catch (e) {
      setError(msg(e));
    }
  }, [from, to, allowed]);

  useEffect(() => { void load(); }, [load]);

  if (!allowed) {
    return (
      <div className="text-center">
        <h1 className="text-3xl font-bold text-gray-900 dark:text-white">Bienvenido</h1>
        <p className="text-gray-600 dark:text-gray-400 mt-2">Sistema de gestión para taller mecánico JS Carrera</p>
      </div>
    );
  }

  const maxMonth = Math.max(1, ...(data?.monthly ?? []).map((m) => Math.max(m.revenue, m.cash)));

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-bold text-gray-900 dark:text-white">Dashboard</h1>
        <div className="flex flex-wrap gap-2">
          <input type="date" className={inp} value={from} onChange={(e) => setFrom(e.target.value)} />
          <input type="date" className={inp} value={to} onChange={(e) => setTo(e.target.value)} />
        </div>
      </div>
      {error && <div className="text-red-600">{error}</div>}
      {data && (
        <>
          <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
            <Kpi label="Órdenes abiertas" value={data.openOrders} />
            <Kpi label="Recibidas en el período" value={data.ordersReceived} />
            <Kpi label="Entregadas en el período" value={data.ordersDelivered} />
            <Kpi label="Repuestos con stock bajo" value={data.lowStockParts} warn={data.lowStockParts > 0} />
          </div>

          {data.finance && (
            <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
              <Kpi label="Ingresos" value={money(data.finance.revenue)} />
              <Kpi label="Costos de órdenes" value={money(data.finance.orderCosts)} />
              <Kpi label="Utilidad bruta" value={money(data.finance.grossProfit)} />
              <Kpi label="Gastos operacionales" value={money(data.finance.operatingExpenses)} />
              <Kpi label="Utilidad neta" value={money(data.finance.netProfit)} warn={data.finance.netProfit < 0} />
              <Kpi label="Caja recibida" value={money(data.finance.cashReceived)} />
              <Kpi label="Por cobrar" value={money(data.finance.receivables)} />
              <Kpi label="Órdenes entregadas (finanzas)" value={data.finance.deliveredOrders} />
            </div>
          )}

          <div className="grid lg:grid-cols-2 gap-4">
            <div className={card}>
              <h2 className="font-semibold mb-2 text-gray-900 dark:text-white">Órdenes por estado</h2>
              <ul className="text-sm text-gray-700 dark:text-gray-300">
                {Object.entries(data.ordersByStatus).map(([k, v]) => (
                  <li key={k} className="flex justify-between border-b dark:border-gray-700 py-1"><span>{k}</span><b>{v}</b></li>
                ))}
              </ul>
            </div>
            <div className={card}>
              <h2 className="font-semibold mb-2 text-gray-900 dark:text-white">Servicios más vendidos</h2>
              <ul className="text-sm text-gray-700 dark:text-gray-300">
                {data.topServices.map((s) => (
                  <li key={s.name} className="flex justify-between border-b dark:border-gray-700 py-1"><span>{s.name}</span><b>{s.count}</b></li>
                ))}
                {data.topServices.length === 0 && <li className="text-gray-500">Sin datos en el período</li>}
              </ul>
            </div>
          </div>

          {data.monthly && (
            <div className={card}>
              <h2 className="font-semibold mb-3 text-gray-900 dark:text-white">Últimos 6 meses (ingresos vs. caja)</h2>
              <div className="flex items-end gap-4 h-40">
                {data.monthly.map((m) => (
                  <div key={m.month} className="flex-1 flex flex-col items-center">
                    <div className="flex items-end gap-1 h-32 w-full justify-center">
                      <div className="w-4 bg-blue-500" title={`Ingresos ${money(m.revenue)}`} style={{ height: `${(m.revenue / maxMonth) * 100}%` }} />
                      <div className="w-4 bg-green-500" title={`Caja ${money(m.cash)}`} style={{ height: `${(m.cash / maxMonth) * 100}%` }} />
                    </div>
                    <span className="text-xs text-gray-500 mt-1">{m.month}</span>
                  </div>
                ))}
              </div>
              <div className="text-xs text-gray-500 mt-2"><span className="text-blue-500">■</span> Ingresos <span className="text-green-500 ml-3">■</span> Caja</div>
            </div>
          )}
        </>
      )}
    </div>
  );
};
