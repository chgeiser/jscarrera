import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { OrdersPage } from '../pages/orders/OrdersPage';
import { api } from '../api/client';
import { catalogApi, customersApi, mechanicsApi, workOrdersApi } from '../api/domain';

const permissions = new Set<string>();
const hasPermission = (permission: string) => permissions.has(permission);
vi.mock('../hooks/usePermissions', () => ({
  usePermissions: () => ({ hasPermission }),
}));

const order = {
  id: 1, number: 42, customerId: 1, vehicleId: 2, status: 'RECEIVED' as const,
  statusLabel: 'Recibida', entryAt: '2026-01-01T00:00:00Z', totalBilled: 100,
  estimatedDelivery: '2026-02-01T12:30:00Z',
};
const detail = {
  order, customerComplaint: 'Ruido', fuelLevel: 'Medio', initialDiagnosis: 'Revisar',
  notes: 'Nota', discount: 10, taxRate: 19, laborTotal: 100, partsTotal: 0,
  items: [], mechanics: [], history: [], nextStatuses: ['IN_DIAGNOSIS', 'CANCELLED'] as const,
  charges: [], paidTotal: 0,
};
const page = { content: [order], totalElements: 1, totalPages: 1, number: 0 };
const emptyPage = { content: [], totalElements: 0, totalPages: 0, number: 0 };

beforeEach(() => {
  permissions.clear();
  vi.spyOn(workOrdersApi, 'list').mockResolvedValue(page);
  vi.spyOn(workOrdersApi, 'get').mockResolvedValue({ ...detail, nextStatuses: [...detail.nextStatuses] });
  vi.spyOn(workOrdersApi, 'attachments').mockResolvedValue([]);
  vi.spyOn(catalogApi, 'services').mockResolvedValue(emptyPage);
  vi.spyOn(catalogApi, 'parts').mockResolvedValue(emptyPage);
  vi.spyOn(mechanicsApi, 'list').mockResolvedValue([]);
  vi.spyOn(customersApi, 'list').mockResolvedValue(emptyPage);
});

afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
});

async function openOrder() {
  render(<OrdersPage />);
  fireEvent.click(await screen.findByRole('button', { name: 'Ver' }));
  await screen.findByText('OT 42 - Recibida');
}

describe('Acciones de órdenes', () => {
  it('edita el motivo preservando todos los demás campos del DTO', async () => {
    permissions.add('ORDER_CREATE');
    const put = vi.spyOn(api, 'put').mockResolvedValue({ data: { ...detail, nextStatuses: [...detail.nextStatuses] } });
    const confirm = vi.spyOn(window, 'confirm');
    const datedOrder = { ...order, estimatedDelivery: '2026-02-01T12:30:45.123456789-03:00' };
    vi.mocked(workOrdersApi.get).mockResolvedValueOnce({
      ...detail, order: datedOrder, nextStatuses: [...detail.nextStatuses],
    });
    await openOrder();
    fireEvent.click(screen.getByRole('button', { name: 'Editar' }));
    fireEvent.change(screen.getByLabelText('Motivo de ingreso'), { target: { value: 'Frenos' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar cambios' }));
    await waitFor(() => expect(put).toHaveBeenCalledWith('/work-orders/1', {
      customerComplaint: 'Frenos', fuelLevel: 'Medio', initialDiagnosis: 'Revisar', notes: 'Nota',
      estimatedDelivery: '2026-02-01T12:30:45.123456789-03:00', discount: 10, taxRate: 19,
    }));
    expect(confirm).not.toHaveBeenCalled();
  });

  it('envía todos los campos editados sin convertir la zona horaria', async () => {
    permissions.add('ORDER_CREATE');
    const put = vi.spyOn(api, 'put').mockResolvedValue({ data: { ...detail, nextStatuses: [...detail.nextStatuses] } });
    await openOrder();
    fireEvent.click(screen.getByRole('button', { name: 'Editar' }));
    for (const [label, value] of Object.entries({
      'Nivel de combustible': 'Lleno', 'Motivo de ingreso': 'Frenos', 'Diagnóstico inicial': 'Pastillas',
      Notas: 'Urgente', 'Fecha estimada (ISO 8601 con zona horaria)': '2026-03-01T10:15:00+05:30',
      Descuento: '12.5', Impuesto: '20.1',
    })) {
      fireEvent.change(screen.getByLabelText(label), { target: { value } });
    }
    fireEvent.click(screen.getByRole('button', { name: 'Guardar cambios' }));
    await waitFor(() => expect(put).toHaveBeenCalledWith('/work-orders/1', {
      fuelLevel: 'Lleno', customerComplaint: 'Frenos', initialDiagnosis: 'Pastillas', notes: 'Urgente',
      estimatedDelivery: '2026-03-01T10:15:00+05:30', discount: 12.5, taxRate: 20.1,
    }));
  });

  it('permite borrar valores opcionales y conserva los nulos sin cambios', async () => {
    permissions.add('ORDER_CREATE');
    vi.mocked(workOrdersApi.get).mockResolvedValueOnce({
      ...detail, fuelLevel: null, initialDiagnosis: null, notes: null,
      nextStatuses: [...detail.nextStatuses],
    } as unknown as Awaited<ReturnType<typeof workOrdersApi.get>>);
    const put = vi.spyOn(api, 'put').mockResolvedValue({ data: { ...detail, nextStatuses: [...detail.nextStatuses] } });
    await openOrder();
    fireEvent.click(screen.getByRole('button', { name: 'Editar' }));
    fireEvent.change(screen.getByLabelText('Motivo de ingreso'), { target: { value: '' } });
    fireEvent.change(screen.getByLabelText('Fecha estimada (ISO 8601 con zona horaria)'), { target: { value: '' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar cambios' }));
    await waitFor(() => expect(put).toHaveBeenCalledWith('/work-orders/1', {
      fuelLevel: null, customerComplaint: null, initialDiagnosis: null, notes: null,
      estimatedDelivery: null, discount: 10, taxRate: 19,
    }));
  });

  it('rechaza fechas inválidas o sin zona y montos negativos o vacíos', async () => {
    permissions.add('ORDER_CREATE');
    const put = vi.spyOn(api, 'put');
    await openOrder();
    fireEvent.click(screen.getByRole('button', { name: 'Editar' }));
    const date = screen.getByLabelText('Fecha estimada (ISO 8601 con zona horaria)');
    for (const value of ['2026-02-30T12:30:00Z', '2026-02-01T12:30:00', '2026-02-01T12:30:00+18:30']) {
      fireEvent.change(date, { target: { value } });
      fireEvent.click(screen.getByRole('button', { name: 'Guardar cambios' }));
      expect(screen.getByRole('alert')).toHaveTextContent('La fecha estimada debe ser válida');
    }
    fireEvent.change(date, { target: { value: '' } });
    fireEvent.change(screen.getByLabelText('Descuento'), { target: { value: '-1' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar cambios' }));
    expect(screen.getByRole('alert')).toHaveTextContent('Descuento debe ser un número');
    fireEvent.change(screen.getByLabelText('Descuento'), { target: { value: '0' } });
    fireEvent.change(screen.getByLabelText('Impuesto'), { target: { value: '' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar cambios' }));
    expect(screen.getByRole('alert')).toHaveTextContent('Impuesto debe ser un número');
    expect(put).not.toHaveBeenCalled();
  });

  it('anula solamente tras confirmar mediante la transición existente', async () => {
    permissions.add('ORDER_STATUS');
    const changeStatus = vi.spyOn(workOrdersApi, 'changeStatus').mockResolvedValue({
      ...detail, order: { ...order, status: 'CANCELLED', statusLabel: 'Cancelada' }, nextStatuses: [],
    });
    vi.spyOn(window, 'confirm').mockReturnValueOnce(false).mockReturnValueOnce(true);
    await openOrder();
    fireEvent.click(screen.getByRole('button', { name: 'Anular' }));
    expect(changeStatus).not.toHaveBeenCalled();
    fireEvent.click(screen.getByRole('button', { name: 'Anular' }));
    await waitFor(() => expect(changeStatus).toHaveBeenCalledWith(1, 'CANCELLED'));
    expect(await screen.findByText('OT 42 - Cancelada')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Anular' })).not.toBeInTheDocument();
  });

  it('respeta permisos, transiciones y pagos', async () => {
    permissions.add('ORDER_STATUS');
    vi.mocked(workOrdersApi.get).mockResolvedValueOnce({ ...detail, paidTotal: 50, nextStatuses: [...detail.nextStatuses] });
    await openOrder();
    expect(screen.queryByRole('button', { name: 'Editar' })).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Anular' })).toBeDisabled();
    expect(screen.getByText(/no se puede anular una orden con pagos/i)).toBeInTheDocument();
    cleanup();
    vi.mocked(workOrdersApi.get).mockResolvedValueOnce({ ...detail, nextStatuses: ['IN_DIAGNOSIS'] });
    await openOrder();
    expect(screen.queryByRole('button', { name: 'Anular' })).not.toBeInTheDocument();
  });

  it('muestra errores del servidor y conserva el formulario', async () => {
    permissions.add('ORDER_CREATE');
    vi.spyOn(api, 'put').mockRejectedValue(new Error('Error al guardar'));
    await openOrder();
    fireEvent.click(screen.getByRole('button', { name: 'Editar' }));
    fireEvent.click(screen.getByRole('button', { name: 'Guardar cambios' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Error al guardar');
    expect(screen.getByLabelText('Motivo de ingreso')).toHaveValue('Ruido');
  });

  it('muestra el error de anulación y conserva la orden', async () => {
    permissions.add('ORDER_STATUS');
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    vi.spyOn(workOrdersApi, 'changeStatus').mockRejectedValue(new Error('No se puede anular'));
    await openOrder();
    fireEvent.click(screen.getByRole('button', { name: 'Anular' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('No se puede anular');
    expect(screen.getByText('OT 42 - Recibida')).toBeInTheDocument();
  });

  it('no ofrece edición para órdenes cerradas ni anulación sin permiso', async () => {
    permissions.add('ORDER_CREATE');
    vi.mocked(workOrdersApi.get).mockResolvedValueOnce({
      ...detail, order: { ...order, status: 'DELIVERED', statusLabel: 'Entregada' }, nextStatuses: [],
    });
    render(<OrdersPage />);
    fireEvent.click(await screen.findByRole('button', { name: 'Ver' }));
    await screen.findByText('OT 42 - Entregada');
    expect(screen.queryByRole('button', { name: 'Editar' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Anular' })).not.toBeInTheDocument();
  });
});
