import React, { useCallback, useEffect, useState } from 'react';
import axios from 'axios';
import { Category, CatalogService, SparePart, catalogApi } from '../../api/domain';

const msg = (e: unknown) => (axios.isAxiosError(e) ? (e.response?.data?.message ?? e.message) : String(e));

export const CatalogPage: React.FC = () => {
  const [categories, setCategories] = useState<Category[]>([]);
  const [services, setServices] = useState<CatalogService[]>([]);
  const [parts, setParts] = useState<SparePart[]>([]);
  const [error, setError] = useState('');
  const [category, setCategory] = useState('');
  const [svc, setSvc] = useState({ categoryId: '', code: '', name: '', laborPrice: '', estimatedMinutes: '' });
  const [part, setPart] = useState({ sku: '', name: '', brand: '', unitCost: '', unitPrice: '', minStock: '' });
  const [stock, setStock] = useState<Record<number, string>>({});

  const load = useCallback(async () => {
    try {
      const [c, s, p] = await Promise.all([catalogApi.categories(), catalogApi.services(), catalogApi.parts()]);
      setCategories(c);
      setServices(s.content);
      setParts(p.content);
    } catch (e) {
      setError(msg(e));
    }
  }, []);

  useEffect(() => { void load(); }, [load]);

  const run = async (fn: () => Promise<unknown>) => {
    setError('');
    try {
      await fn();
      await load();
    } catch (e) {
      setError(msg(e));
    }
  };

  return (
    <div className="space-y-8">
      <h1 className="text-2xl font-bold text-gray-900 dark:text-white">Catálogo e inventario</h1>
      {error && <p className="text-red-600">{error}</p>}

      <section className="space-y-3">
        <h2 className="text-xl font-semibold text-gray-900 dark:text-white">Categorías</h2>
        <form className="flex gap-2" onSubmit={(e) => { e.preventDefault(); void run(async () => { await catalogApi.createCategory(category); setCategory(''); }); }}>
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Nueva categoría" required value={category} onChange={(e) => setCategory(e.target.value)} />
          <button className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">Agregar</button>
        </form>
        <p className="text-gray-700 dark:text-gray-300">{categories.map((c) => c.name).join(' · ')}</p>
      </section>

      <section className="space-y-3">
        <h2 className="text-xl font-semibold text-gray-900 dark:text-white">Servicios</h2>
        <form className="flex flex-wrap gap-2" onSubmit={(e) => {
          e.preventDefault();
          void run(async () => {
            await catalogApi.createService({
              categoryId: Number(svc.categoryId), code: svc.code, name: svc.name,
              laborPrice: Number(svc.laborPrice || 0), estimatedMinutes: Number(svc.estimatedMinutes || 0),
            });
            setSvc({ categoryId: '', code: '', name: '', laborPrice: '', estimatedMinutes: '' });
          });
        }}>
          <select className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" required value={svc.categoryId} onChange={(e) => setSvc({ ...svc, categoryId: e.target.value })}>
            <option value="">Categoría…</option>
            {categories.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
          </select>
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Código" required value={svc.code} onChange={(e) => setSvc({ ...svc, code: e.target.value })} />
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Nombre" required value={svc.name} onChange={(e) => setSvc({ ...svc, name: e.target.value })} />
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Precio M.O." type="number" min="0" value={svc.laborPrice} onChange={(e) => setSvc({ ...svc, laborPrice: e.target.value })} />
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Minutos" type="number" min="0" value={svc.estimatedMinutes} onChange={(e) => setSvc({ ...svc, estimatedMinutes: e.target.value })} />
          <button className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">Agregar</button>
        </form>
        <table className="w-full">
          <thead><tr><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Código</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Servicio</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Min</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Precio</th></tr></thead>
          <tbody>
            {services.map((s) => (
              <tr key={s.id} className="border-t dark:border-gray-700">
                <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{s.code}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{s.name}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{s.estimatedMinutes}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{s.laborPrice}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>

      <section className="space-y-3">
        <h2 className="text-xl font-semibold text-gray-900 dark:text-white">Repuestos</h2>
        <form className="flex flex-wrap gap-2" onSubmit={(e) => {
          e.preventDefault();
          void run(async () => {
            await catalogApi.createPart({
              sku: part.sku, name: part.name, brand: part.brand || undefined,
              unitCost: Number(part.unitCost || 0), unitPrice: Number(part.unitPrice || 0), minStock: Number(part.minStock || 0),
            });
            setPart({ sku: '', name: '', brand: '', unitCost: '', unitPrice: '', minStock: '' });
          });
        }}>
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="SKU" required value={part.sku} onChange={(e) => setPart({ ...part, sku: e.target.value })} />
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Nombre" required value={part.name} onChange={(e) => setPart({ ...part, name: e.target.value })} />
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Marca" value={part.brand} onChange={(e) => setPart({ ...part, brand: e.target.value })} />
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Costo" type="number" min="0" value={part.unitCost} onChange={(e) => setPart({ ...part, unitCost: e.target.value })} />
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Precio" type="number" min="0" value={part.unitPrice} onChange={(e) => setPart({ ...part, unitPrice: e.target.value })} />
          <input className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Stock mín." type="number" min="0" value={part.minStock} onChange={(e) => setPart({ ...part, minStock: e.target.value })} />
          <button className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">Agregar</button>
        </form>
        <table className="w-full">
          <thead><tr><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">SKU</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Repuesto</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Precio</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Stock</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Ingreso de stock</th></tr></thead>
          <tbody>
            {parts.map((p) => (
              <tr key={p.id} className="border-t dark:border-gray-700">
                <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{p.sku}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{p.name}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{p.unitPrice}</td>
                <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100"><span className={p.lowStock ? 'text-red-600 font-semibold' : ''}>{p.stock}</span></td>
                <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">
                  <form className="flex gap-2" onSubmit={(e) => {
                    e.preventDefault();
                    void run(async () => {
                      await catalogApi.moveStock(p.id, { type: 'IN', quantity: Number(stock[p.id] || 0), reason: 'Ingreso manual' });
                      setStock({ ...stock, [p.id]: '' });
                    });
                  }}>
                    <input className="border rounded px-2 py-1 w-24 dark:bg-gray-800 dark:border-gray-600 dark:text-white" type="number" min="0.01" step="0.01" required
                      value={stock[p.id] ?? ''} onChange={(e) => setStock({ ...stock, [p.id]: e.target.value })} />
                    <button className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">+</button>
                  </form>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </section>
    </div>
  );
};