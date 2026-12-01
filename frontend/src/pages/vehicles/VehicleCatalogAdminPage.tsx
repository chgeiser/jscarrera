import React, { useCallback, useEffect, useState } from 'react';
import axios from 'axios';
import { CatalogItem, vehicleCatalogApi } from '../../api/domain';

const msg = (e: unknown) => (axios.isAxiosError(e) ? (e.response?.data?.message ?? e.message) : String(e));
const input = 'border rounded px-3 py-2 dark:bg-gray-800 dark:border-gray-600 dark:text-white';
const linkBtn = 'text-blue-600 hover:underline text-sm';

interface ListProps {
  title: string;
  items: CatalogItem[];
  selectedId?: number;
  onSelect?: (item: CatalogItem) => void;
  onCreate: (name: string) => Promise<void>;
  onRename: (item: CatalogItem, name: string) => Promise<void>;
  onToggle: (item: CatalogItem) => Promise<void>;
  disabled?: boolean;
}

const NameList: React.FC<ListProps> = ({ title, items, selectedId, onSelect, onCreate, onRename, onToggle, disabled }) => {
  const [name, setName] = useState('');
  const [filter, setFilter] = useState('');
  const visible = items.filter((i) => i.name.toLowerCase().includes(filter.toLowerCase()));

  const add = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) return;
    await onCreate(name.trim());
    setName('');
  };

  const rename = async (item: CatalogItem) => {
    const next = window.prompt('Nuevo nombre', item.name);
    if (next && next.trim() && next.trim() !== item.name) await onRename(item, next.trim());
  };

  return (
    <div className="flex-1 min-w-[280px] space-y-3">
      <h2 className="text-lg font-semibold text-gray-900 dark:text-white">{title}</h2>
      <form onSubmit={add} className="flex gap-2">
        <input className={`${input} flex-1`} placeholder="Nuevo nombre" maxLength={60} disabled={disabled} value={name} onChange={(e) => setName(e.target.value)} />
        <button className="bg-blue-600 text-white rounded px-4 py-2 hover:bg-blue-700 disabled:opacity-50" type="submit" disabled={disabled}>Agregar</button>
      </form>
      <input className={`${input} w-full`} placeholder="Filtrar" value={filter} onChange={(e) => setFilter(e.target.value)} />
      <ul className="divide-y dark:divide-gray-700 border rounded dark:border-gray-700 max-h-[28rem] overflow-y-auto">
        {visible.map((i) => (
          <li key={i.id} className={`flex items-center justify-between px-3 py-2 ${selectedId === i.id ? 'bg-blue-50 dark:bg-gray-800' : ''}`}>
            <button type="button" className={`text-left flex-1 ${i.active ? 'text-gray-900 dark:text-gray-100' : 'text-gray-400 line-through'}`} onClick={() => onSelect?.(i)} disabled={!onSelect}>
              {i.name}
            </button>
            <span className="flex gap-3">
              <button type="button" className={linkBtn} onClick={() => void rename(i)}>Renombrar</button>
              <button type="button" className={linkBtn} onClick={() => void onToggle(i)}>{i.active ? 'Desactivar' : 'Activar'}</button>
            </span>
          </li>
        ))}
        {visible.length === 0 && <li className="px-3 py-2 text-gray-500">Sin datos</li>}
      </ul>
    </div>
  );
};

export const VehicleCatalogAdminPage: React.FC = () => {
  const [brands, setBrands] = useState<CatalogItem[]>([]);
  const [models, setModels] = useState<CatalogItem[]>([]);
  const [brand, setBrand] = useState<CatalogItem | null>(null);
  const [error, setError] = useState('');

  const run = async (fn: () => Promise<unknown>) => {
    setError('');
    try {
      await fn();
    } catch (e) {
      setError(msg(e));
    }
  };

  const loadBrands = useCallback(() => run(async () => setBrands(await vehicleCatalogApi.adminBrands())), []);
  const loadModels = useCallback((id: number) => run(async () => setModels(await vehicleCatalogApi.adminModels(id))), []);

  useEffect(() => { void loadBrands(); }, [loadBrands]);
  useEffect(() => {
    if (brand) void loadModels(brand.id); else setModels([]);
  }, [brand, loadModels]);

  const afterBrandChange = (changed?: CatalogItem) => async () => {
    await loadBrands();
    if (changed && brand?.id === changed.id) setBrand(changed);
  };

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900 dark:text-white">Marcas y modelos de vehículos</h1>
      {error && <p className="text-red-600">{error}</p>}
      <div className="flex flex-wrap gap-8">
        <NameList
          title="Marcas"
          items={brands}
          selectedId={brand?.id}
          onSelect={setBrand}
          onCreate={(n) => run(async () => { await vehicleCatalogApi.createBrand(n); await loadBrands(); })}
          onRename={(i, n) => run(async () => { const c = await vehicleCatalogApi.renameBrand(i.id, n); await afterBrandChange(c)(); })}
          onToggle={(i) => run(async () => { const c = await vehicleCatalogApi.setBrandActive(i.id, !i.active); await afterBrandChange(c)(); })}
        />
        <NameList
          title={brand ? `Modelos de ${brand.name}` : 'Modelos'}
          items={models}
          disabled={!brand}
          onCreate={(n) => run(async () => { await vehicleCatalogApi.createModel(brand!.id, n); await loadModels(brand!.id); })}
          onRename={(i, n) => run(async () => { await vehicleCatalogApi.renameModel(i.id, n); await loadModels(brand!.id); })}
          onToggle={(i) => run(async () => { await vehicleCatalogApi.setModelActive(i.id, !i.active); await loadModels(brand!.id); })}
        />
      </div>
      {!brand && <p className="text-gray-500">Selecciona una marca para ver y editar sus modelos.</p>}
      <p className="text-sm text-gray-500">Los elementos desactivados dejan de aparecer en el formulario de vehículos; los vehículos ya registrados no cambian.</p>
    </div>
  );
};
