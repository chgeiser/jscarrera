import React, { useCallback, useEffect, useRef, useState } from 'react';
import axios from 'axios';
import { Category, CatalogService, Page, SparePart, catalogApi } from '../../api/domain';
import { api } from '../../api/client';
import { usePermissions } from '../../hooks/usePermissions';

const msg = (e: unknown) => (axios.isAxiosError(e) ? (e.response?.data?.message ?? e.message) : String(e));
type ServiceResponse = CatalogService & { description: string | null; estimatedCost: number };
const emptyService = { categoryId: '', code: '', name: '', laborPrice: '', estimatedMinutes: '' };
const emptyPart = { sku: '', name: '', brand: '', unitCost: '', unitPrice: '', minStock: '' };

export const CatalogPage: React.FC = () => {
  const { hasPermission } = usePermissions();
  const canManage = hasPermission('CATALOG_MANAGE');
  const [categories, setCategories] = useState<Category[]>([]);
  const [services, setServices] = useState<ServiceResponse[]>([]);
  const [parts, setParts] = useState<SparePart[]>([]);
  const [error, setError] = useState('');
  const [category, setCategory] = useState('');
  const [svc, setSvc] = useState(emptyService);
  const [part, setPart] = useState(emptyPart);
  const [editingCategory, setEditingCategory] = useState<Category | null>(null);
  const [editingService, setEditingService] = useState<ServiceResponse | null>(null);
  const [editingPart, setEditingPart] = useState<SparePart | null>(null);
  const [stock, setStock] = useState<Record<number, string>>({});
  const [pending, setPending] = useState(false);
  const pendingRef = useRef(false);

  const load = useCallback(async () => {
    try {
      const [c, s, p] = await Promise.all([
        catalogApi.categories(),
        api.get<Page<ServiceResponse>>('/catalog/services', { params: { q: '', size: 100 } }),
        catalogApi.parts(),
      ]);
      setCategories(c);
      setServices(s.data.content);
      setParts(p.content);
    } catch (e) {
      setError(msg(e));
    }
  }, []);

  useEffect(() => { void load(); }, [load]);

  const run = async (fn: () => Promise<unknown>) => {
    if (pendingRef.current) return;
    pendingRef.current = true;
    setPending(true);
    setError('');
    try {
      await fn();
      await load();
    } catch (e) {
      setError(msg(e));
    } finally {
      pendingRef.current = false;
      setPending(false);
    }
  };

  const deactivate = (kind: 'categories' | 'services' | 'parts', item: Category | ServiceResponse | SparePart) => {
    if (!canManage || pendingRef.current || !window.confirm(`¿Desactivar ${item.name}? Se conservará el historial.`)) return;
    void run(async () => {
      if (kind === 'categories') {
        await api.put(`/catalog/categories/${item.id}`, { name: item.name }, { params: { active: false } });
        if (editingCategory?.id === item.id) { setEditingCategory(null); setCategory(''); }
      } else {
        await api.patch(`/catalog/${kind}/${item.id}/active`, null, { params: { value: false } });
        if (kind === 'services' && editingService?.id === item.id) { setEditingService(null); setSvc(emptyService); }
        if (kind === 'parts' && editingPart?.id === item.id) { setEditingPart(null); setPart(emptyPart); }
      }
    });
  };

  return (
    <div className="space-y-8" aria-busy={pending}>
      <h1 className="text-2xl font-bold text-gray-900 dark:text-white">Catálogo e inventario</h1>
      {pending && <p role="status">Guardando cambios…</p>}
      {error && <p role="alert" className="text-red-600">{error}</p>}

      <section className="space-y-3">
        <h2 className="text-xl font-semibold text-gray-900 dark:text-white">Categorías</h2>
        {canManage && <form className="flex gap-2" onSubmit={(e) => { e.preventDefault(); void run(async () => {
          if (editingCategory) await api.put(`/catalog/categories/${editingCategory.id}`, { name: category });
          else await catalogApi.createCategory(category);
          setCategory(''); setEditingCategory(null);
        }); }}>
          <fieldset disabled={pending} className="contents">
          <input aria-label="Nombre de categoría" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Nueva categoría" required value={category} onChange={(e) => setCategory(e.target.value)} />
          <button className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">{editingCategory ? 'Guardar categoría' : 'Agregar'}</button>
          {editingCategory && <button type="button" onClick={() => { setEditingCategory(null); setCategory(''); }}>Cancelar</button>}
          </fieldset>
        </form>}
        <ul className="text-gray-700 dark:text-gray-300 space-y-2">
          {categories.map((c) => <li key={c.id} className="flex gap-3 items-center">
            <span>{c.name}{!c.active && ' (Inactiva)'}</span>
            {canManage && <button type="button" disabled={pending} aria-label={`Editar categoría ${c.name}`} onClick={() => { setEditingCategory(c); setCategory(c.name); }}>Editar</button>}
            {canManage && c.active && <button type="button" disabled={pending} aria-label={`Desactivar categoría ${c.name}`} onClick={() => deactivate('categories', c)}>Desactivar</button>}
          </li>)}
        </ul>
      </section>

      <section className="space-y-3">
        <h2 className="text-xl font-semibold text-gray-900 dark:text-white">Servicios</h2>
        {canManage && <form className="flex flex-wrap gap-2" onSubmit={(e) => {
          e.preventDefault();
          if (pendingRef.current) return;
          if (!categories.some((c) => c.id === Number(svc.categoryId) && (c.active || editingService?.categoryId === c.id))) {
            setError('Selecciona una categoría activa.');
            return;
          }
          void run(async () => {
            const body = {
              categoryId: Number(svc.categoryId), code: svc.code, name: svc.name,
              laborPrice: Number(svc.laborPrice || 0), estimatedMinutes: Number(svc.estimatedMinutes || 0),
            };
            if (editingService) await api.put(`/catalog/services/${editingService.id}`, { ...body, description: editingService.description, estimatedCost: editingService.estimatedCost });
            else await catalogApi.createService(body);
            setSvc(emptyService); setEditingService(null);
          });
        }}>
          <fieldset disabled={pending} className="contents">
          <select aria-label="Categoría de servicio" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" required value={svc.categoryId} onChange={(e) => setSvc({ ...svc, categoryId: e.target.value })}>
            <option value="">Categoría…</option>
            {categories.filter((c) => c.active || editingService?.categoryId === c.id).map((c) => <option key={c.id} value={c.id}>{c.name}{!c.active && ' (Inactiva)'}</option>)}
          </select>
          <input aria-label="Código de servicio" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Código" required value={svc.code} onChange={(e) => setSvc({ ...svc, code: e.target.value })} />
          <input aria-label="Nombre de servicio" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Nombre" required value={svc.name} onChange={(e) => setSvc({ ...svc, name: e.target.value })} />
          <input aria-label="Precio de mano de obra" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Precio M.O." type="number" min="0" step="any" value={svc.laborPrice} onChange={(e) => setSvc({ ...svc, laborPrice: e.target.value })} />
          <input aria-label="Minutos estimados" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Minutos" type="number" min="0" value={svc.estimatedMinutes} onChange={(e) => setSvc({ ...svc, estimatedMinutes: e.target.value })} />
          <button className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">{editingService ? 'Guardar servicio' : 'Agregar'}</button>
          {editingService && <button type="button" onClick={() => { setEditingService(null); setSvc(emptyService); }}>Cancelar</button>}
          </fieldset>
        </form>}
        <table className="w-full">
          <thead><tr><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Código</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Servicio</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Min</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Precio</th>{canManage && <th className="px-4 py-2 text-left">Acciones</th>}</tr></thead>
          <tbody>
            {services.map((s) => (
              <tr key={s.id} className="border-t dark:border-gray-700">
                <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{s.code}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{s.name}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{s.estimatedMinutes}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{s.laborPrice}</td>
                {canManage && <td className="px-4 py-2"><button type="button" disabled={pending} aria-label={`Editar servicio ${s.name}`} onClick={() => { setEditingService(s); setSvc({ categoryId: String(s.categoryId), code: s.code, name: s.name, laborPrice: String(s.laborPrice), estimatedMinutes: String(s.estimatedMinutes) }); }}>Editar</button>{' '}
                  {s.active && <button type="button" disabled={pending} aria-label={`Desactivar servicio ${s.name}`} onClick={() => deactivate('services', s)}>Desactivar</button>}</td>}
              </tr>
            ))}
          </tbody>
        </table>
      </section>

      <section className="space-y-3">
        <h2 className="text-xl font-semibold text-gray-900 dark:text-white">Repuestos</h2>
        {canManage && <form className="flex flex-wrap gap-2" onSubmit={(e) => {
          e.preventDefault();
          void run(async () => {
            const body = {
              sku: part.sku, name: part.name,
              brand: editingPart && part.brand === (editingPart.brand ?? '') ? editingPart.brand : part.brand || undefined,
              unitCost: Number(part.unitCost || 0), unitPrice: Number(part.unitPrice || 0), minStock: Number(part.minStock || 0),
            };
            if (editingPart) await api.put(`/catalog/parts/${editingPart.id}`, body);
            else await catalogApi.createPart(body);
            setPart(emptyPart); setEditingPart(null);
          });
        }}>
          <fieldset disabled={pending} className="contents">
          <input aria-label="SKU de repuesto" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="SKU" required value={part.sku} onChange={(e) => setPart({ ...part, sku: e.target.value })} />
          <input aria-label="Nombre de repuesto" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Nombre" required value={part.name} onChange={(e) => setPart({ ...part, name: e.target.value })} />
          <input aria-label="Marca de repuesto" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Marca" value={part.brand} onChange={(e) => setPart({ ...part, brand: e.target.value })} />
          <input aria-label="Costo de repuesto" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Costo" type="number" min="0" step="any" value={part.unitCost} onChange={(e) => setPart({ ...part, unitCost: e.target.value })} />
          <input aria-label="Precio de repuesto" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Precio" type="number" min="0" step="any" value={part.unitPrice} onChange={(e) => setPart({ ...part, unitPrice: e.target.value })} />
          <input aria-label="Stock mínimo" className="border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white" placeholder="Stock mín." type="number" min="0" step="any" value={part.minStock} onChange={(e) => setPart({ ...part, minStock: e.target.value })} />
          <button className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">{editingPart ? 'Guardar repuesto' : 'Agregar'}</button>
          {editingPart && <button type="button" onClick={() => { setEditingPart(null); setPart(emptyPart); }}>Cancelar</button>}
          </fieldset>
        </form>}
        <table className="w-full">
          <thead><tr><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">SKU</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Repuesto</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Precio</th><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Stock</th>{canManage && <><th className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">Ingreso de stock</th><th className="px-4 py-2 text-left">Acciones</th></>}</tr></thead>
          <tbody>
            {parts.map((p) => (
              <tr key={p.id} className="border-t dark:border-gray-700">
                <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{p.sku}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{p.name}</td><td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">{p.unitPrice}</td>
                <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100"><span className={p.lowStock ? 'text-red-600 font-semibold' : ''}>{p.stock}</span></td>
                {canManage && <td className="px-4 py-2 text-left text-gray-900 dark:text-gray-100">
                  <form className="flex gap-2" onSubmit={(e) => {
                    e.preventDefault();
                    void run(async () => {
                      await catalogApi.moveStock(p.id, { type: 'IN', quantity: Number(stock[p.id] || 0), reason: 'Ingreso manual' });
                      setStock({ ...stock, [p.id]: '' });
                    });
                  }}>
                    <fieldset disabled={pending} className="contents">
                    <input aria-label={`Ingreso de stock ${p.name}`} className="border rounded px-2 py-1 w-24 dark:bg-gray-800 dark:border-gray-600 dark:text-white" type="number" min="0.01" step="0.01" required
                      value={stock[p.id] ?? ''} onChange={(e) => setStock({ ...stock, [p.id]: e.target.value })} />
                    <button aria-label={`Registrar ingreso de ${p.name}`} className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700" type="submit">+</button>
                    </fieldset>
                  </form>
                </td>}
                {canManage && <td className="px-4 py-2"><button type="button" disabled={pending} aria-label={`Editar repuesto ${p.name}`} onClick={() => { setEditingPart(p); setPart({ sku: p.sku, name: p.name, brand: p.brand ?? '', unitCost: String(p.unitCost), unitPrice: String(p.unitPrice), minStock: String(p.minStock) }); }}>Editar</button>{' '}
                  {p.active && <button type="button" disabled={pending} aria-label={`Desactivar repuesto ${p.name}`} onClick={() => deactivate('parts', p)}>Desactivar</button>}</td>}
              </tr>
            ))}
          </tbody>
        </table>
      </section>
    </div>
  );
};