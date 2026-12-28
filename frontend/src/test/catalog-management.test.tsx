import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { CatalogPage } from '../pages/catalog/CatalogPage';
import { api } from '../api/client';
import { catalogApi } from '../api/domain';

let canManage = true;
vi.mock('../hooks/usePermissions', () => ({
  usePermissions: () => ({ hasPermission: () => canManage }),
}));

const category = { id: 1, name: 'Motor', active: true };
const inactive = { id: 2, name: 'Antigua', active: false };
const service = { id: 3, categoryId: 1, code: 'S1', name: 'Cambio', estimatedMinutes: 45, laborPrice: 12.5, description: 'Detalle', estimatedCost: 7.25, active: true };
const part = { id: 4, sku: 'P1', name: 'Filtro', brand: 'Marca', unitCost: 4.5, unitPrice: 10.5, stock: 3, minStock: 1.5, lowStock: false, active: true };
const page = <T,>(item: T) => ({ content: [item], totalElements: 1, totalPages: 1, number: 0 });

beforeEach(() => {
  canManage = true;
  vi.spyOn(catalogApi, 'categories').mockResolvedValue([category, inactive]);
  vi.spyOn(api, 'get').mockResolvedValue({ data: page(service) });
  vi.spyOn(catalogApi, 'parts').mockResolvedValue(page(part));
});

afterEach(() => { cleanup(); vi.restoreAllMocks(); });

describe('Gestión del catálogo', () => {
  it('edita los tres tipos preservando los campos de los DTO', async () => {
    const put = vi.spyOn(api, 'put').mockResolvedValue({ data: {} });
    render(<CatalogPage />);
    fireEvent.click(await screen.findByRole('button', { name: 'Editar categoría Motor' }));
    fireEvent.change(screen.getByLabelText('Nombre de categoría'), { target: { value: 'Mecánica' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar categoría' }));
    await waitFor(() => expect(put).toHaveBeenCalledWith('/catalog/categories/1', { name: 'Mecánica' }));

    await waitFor(() => expect(screen.getByRole('button', { name: 'Editar servicio Cambio' })).toBeEnabled());
    fireEvent.click(screen.getByRole('button', { name: 'Editar servicio Cambio' }));
    fireEvent.change(screen.getAllByPlaceholderText('Nombre')[0], { target: { value: 'Cambio completo' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar servicio' }));
    await waitFor(() => expect(put).toHaveBeenCalledWith('/catalog/services/3', {
      categoryId: 1, code: 'S1', name: 'Cambio completo', estimatedMinutes: 45, laborPrice: 12.5,
      description: 'Detalle', estimatedCost: 7.25,
    }));

    await waitFor(() => expect(screen.getByRole('button', { name: 'Editar repuesto Filtro' })).toBeEnabled());
    fireEvent.click(screen.getByRole('button', { name: 'Editar repuesto Filtro' }));
    fireEvent.change(screen.getAllByPlaceholderText('Nombre')[1], { target: { value: 'Filtro nuevo' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar repuesto' }));
    await waitFor(() => expect(put).toHaveBeenCalledWith('/catalog/parts/4', {
      sku: 'P1', name: 'Filtro nuevo', brand: 'Marca', unitCost: 4.5, unitPrice: 10.5, minStock: 1.5,
    }));
  });

  it('solo desactiva después de confirmar, sin borrar', async () => {
    const put = vi.spyOn(api, 'put').mockResolvedValue({ data: {} });
    const patch = vi.spyOn(api, 'patch').mockResolvedValue({ data: {} });
    const confirm = vi.spyOn(window, 'confirm').mockReturnValueOnce(false).mockReturnValue(true);
    render(<CatalogPage />);
    const categoryButton = await screen.findByRole('button', { name: 'Desactivar categoría Motor' });
    fireEvent.click(categoryButton);
    expect(put).not.toHaveBeenCalled();
    fireEvent.click(categoryButton);
    await waitFor(() => expect(put).toHaveBeenCalledWith('/catalog/categories/1', { name: 'Motor' }, { params: { active: false } }));
    await waitFor(() => expect(screen.getByRole('button', { name: 'Desactivar servicio Cambio' })).toBeEnabled());
    fireEvent.click(screen.getByRole('button', { name: 'Desactivar servicio Cambio' }));
    await waitFor(() => expect(patch).toHaveBeenCalledWith('/catalog/services/3/active', null, { params: { value: false } }));
    await waitFor(() => expect(screen.getByRole('button', { name: 'Desactivar repuesto Filtro' })).toBeEnabled());
    fireEvent.click(screen.getByRole('button', { name: 'Desactivar repuesto Filtro' }));
    await waitFor(() => expect(patch).toHaveBeenCalledWith('/catalog/parts/4/active', null, { params: { value: false } }));
    expect(confirm).toHaveBeenCalledTimes(4);
  });

  it('excluye categorías inactivas al crear, pero conserva una categoría histórica al editar', async () => {
    vi.mocked(api.get).mockResolvedValue({ data: page({ ...service, categoryId: 2 }) });
    const put = vi.spyOn(api, 'put').mockResolvedValue({ data: {} });
    render(<CatalogPage />);
    await screen.findByRole('option', { name: 'Motor' });
    expect(screen.queryByRole('option', { name: /Antigua/ })).not.toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Editar servicio Cambio' }));
    const select = screen.getByLabelText('Categoría de servicio');
    expect(screen.getByRole('option', { name: 'Antigua (Inactiva)' })).toBeEnabled();
    expect(select).toHaveValue('2');
    expect(select.closest('form')?.checkValidity()).toBe(true);
    fireEvent.click(screen.getByRole('button', { name: 'Guardar servicio' }));
    await waitFor(() => expect(put).toHaveBeenCalledWith('/catalog/services/3', expect.objectContaining({ categoryId: 2 })));
    expect(api.get).toHaveBeenCalledWith('/catalog/services', { params: { q: '', size: 100 } });
  });

  it('muestra datos sin controles de modificación para usuarios sin permiso', async () => {
    canManage = false;
    render(<CatalogPage />);
    await screen.findByText('Cambio');
    expect(screen.getByText('Filtro')).toBeInTheDocument();
    expect(screen.queryByRole('button')).not.toBeInTheDocument();
  });

  it('conserva el formulario de edición cuando falla el guardado', async () => {
    vi.spyOn(api, 'put').mockRejectedValue(new Error('Error de conexión'));
    render(<CatalogPage />);
    fireEvent.click(await screen.findByRole('button', { name: 'Editar servicio Cambio' }));
    fireEvent.change(screen.getByLabelText('Nombre de servicio'), { target: { value: 'Nuevo nombre' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar servicio' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Error de conexión');
    expect(screen.getByLabelText('Nombre de servicio')).toHaveValue('Nuevo nombre');
  });

  it('bloquea ediciones y envíos mientras guarda, y permite editar otro servicio al terminar', async () => {
    let resolveSave!: () => void;
    const save = new Promise<void>((resolve) => { resolveSave = resolve; });
    const put = vi.spyOn(api, 'put').mockImplementation(async () => { await save; return { data: {} }; });
    vi.mocked(api.get).mockResolvedValue({ data: { ...page(service), content: [service, { ...service, id: 5, name: 'Revisión' }] } });

    render(<CatalogPage />);
    fireEvent.click(await screen.findByRole('button', { name: 'Editar servicio Cambio' }));
    fireEvent.change(screen.getByLabelText('Nombre de servicio'), { target: { value: 'Cambio completo' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar servicio' }));

    expect(screen.getByRole('status')).toHaveTextContent('Guardando');
    expect(screen.getByLabelText('Nombre de servicio')).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Cancelar' })).toBeDisabled();
    const editOther = screen.getByRole('button', { name: 'Editar servicio Revisión' });
    expect(editOther).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Desactivar categoría Motor' })).toBeDisabled();
    expect(screen.getByLabelText('Ingreso de stock Filtro')).toBeDisabled();
    fireEvent.click(editOther);
    fireEvent.submit(screen.getByLabelText('Nombre de servicio').closest('form')!);
    expect(put).toHaveBeenCalledTimes(1);
    expect(screen.getByLabelText('Nombre de servicio')).toHaveValue('Cambio completo');

    await act(async () => { resolveSave(); });
    await waitFor(() => expect(editOther).toBeEnabled());
    fireEvent.click(editOther);
    expect(screen.getByLabelText('Nombre de servicio')).toHaveValue('Revisión');
  });

  it('desbloquea y conserva la edición y el error si falla la desactivación', async () => {
    let rejectDeactivate!: (error: Error) => void;
    const request = new Promise<void>((_resolve, reject) => { rejectDeactivate = reject; });
    vi.spyOn(api, 'patch').mockImplementation(async () => { await request; return { data: {} }; });
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    render(<CatalogPage />);
    fireEvent.click(await screen.findByRole('button', { name: 'Editar servicio Cambio' }));
    fireEvent.change(screen.getByLabelText('Nombre de servicio'), { target: { value: 'Sin guardar' } });
    fireEvent.click(screen.getByRole('button', { name: 'Desactivar servicio Cambio' }));
    expect(screen.getByRole('button', { name: 'Editar servicio Cambio' })).toBeDisabled();
    expect(screen.getByLabelText('Nombre de servicio')).toBeDisabled();
    await act(async () => { rejectDeactivate(new Error('Error al desactivar')); });
    expect(await screen.findByRole('alert')).toHaveTextContent('Error al desactivar');
    expect(screen.getByLabelText('Nombre de servicio')).toBeEnabled();
    expect(screen.getByLabelText('Nombre de servicio')).toHaveValue('Sin guardar');
  });
});
