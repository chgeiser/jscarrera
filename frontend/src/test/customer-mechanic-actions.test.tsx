import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { CustomersPage } from '../pages/customers/CustomersPage';
import { MechanicsPage } from '../pages/mechanics/MechanicsPage';

const mocks = vi.hoisted(() => ({
  get: vi.fn(), put: vi.fn(), patch: vi.fn(), createCustomer: vi.fn(), createMechanic: vi.fn(),
  permissions: { allowed: true },
}));

vi.mock('../api/client', () => ({ api: { get: mocks.get, put: mocks.put, patch: mocks.patch } }));
vi.mock('../api/domain', () => ({
  customersApi: { create: mocks.createCustomer },
  mechanicsApi: { create: mocks.createMechanic },
}));
vi.mock('../hooks/usePermissions', () => ({
  usePermissions: () => ({ hasPermission: () => mocks.permissions.allowed }),
}));

const customer = {
  id: 1, rut: '1-9', firstName: 'Ana', lastName: null, businessName: 'Empresa',
  phone: null, email: 'ana@example.com', address: 'Calle 1', commune: 'Centro',
  city: 'Santiago', notes: 'Notas', active: true,
};
const mechanic = {
  id: 2, userId: 7, rut: '2-7', fullName: 'Luis', phone: '123', email: 'luis@example.com',
  specialty: null, hiredAt: '2021-02-03', hourlyCost: 123.5, commissionPct: 12.5, active: true,
};

beforeEach(() => {
  mocks.permissions.allowed = true;
  mocks.get.mockImplementation((url: string) => Promise.resolve({
    data: url === '/customers' ? { content: [customer] } : [mechanic],
  }));
  mocks.put.mockResolvedValue({});
  mocks.patch.mockResolvedValue({});
});

afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
  vi.clearAllMocks();
});

describe('Acciones de clientes y mecánicos', () => {
  it('conserva todos los campos del cliente al editar', async () => {
    render(<CustomersPage />);
    fireEvent.click(await screen.findByRole('button', { name: /Editar Ana/ }));
    fireEvent.change(screen.getByLabelText('Nombre'), { target: { value: 'Anita' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));
    await waitFor(() => expect(mocks.put).toHaveBeenCalledWith('/customers/1', {
      rut: '1-9', firstName: 'Anita', lastName: null, businessName: 'Empresa', phone: null,
      email: 'ana@example.com', address: 'Calle 1', commune: 'Centro', city: 'Santiago', notes: 'Notas',
    }));
    await waitFor(() => expect(mocks.get).toHaveBeenCalledTimes(2));
  });

  it('conserva los datos no editados del mecánico y permite valores decimales', async () => {
    render(<MechanicsPage />);
    fireEvent.click(await screen.findByRole('button', { name: 'Editar Luis' }));
    fireEvent.change(screen.getByLabelText('Comisión %'), { target: { value: '15.5' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));
    await waitFor(() => expect(mocks.put).toHaveBeenCalledWith('/mechanics/2', {
      rut: '2-7', fullName: 'Luis', phone: '123', email: 'luis@example.com', specialty: null,
      hiredAt: '2021-02-03', userId: 7, hourlyCost: 123.5, commissionPct: 15.5,
    }));
    await waitFor(() => expect(mocks.get).toHaveBeenCalledTimes(2));
  });

  it.each([
    { Page: CustomersPage, button: /Desactivar Ana/, endpoint: '/customers/1/active' },
    { Page: MechanicsPage, button: /Desactivar Luis/, endpoint: '/mechanics/2/active' },
  ])('solicita confirmación antes de desactivar $endpoint', async ({ Page, button, endpoint }) => {
    const confirm = vi.spyOn(window, 'confirm').mockReturnValueOnce(false).mockReturnValueOnce(true);
    render(<Page />);
    const action = await screen.findByRole('button', { name: button });
    fireEvent.click(action);
    expect(mocks.patch).not.toHaveBeenCalled();
    fireEvent.click(action);
    expect(confirm).toHaveBeenCalledTimes(2);
    await waitFor(() => expect(mocks.patch).toHaveBeenCalledWith(endpoint, null, { params: { value: false } }));
    await waitFor(() => expect(mocks.get).toHaveBeenCalledTimes(2));
  });

  it.each([CustomersPage, MechanicsPage])('oculta escritura sin permiso', async (Page) => {
    mocks.permissions.allowed = false;
    render(<Page />);
    await screen.findByText(Page === CustomersPage ? '1-9' : '2-7');
    expect(screen.queryByRole('button', { name: /Editar|Desactivar|Agregar/ })).not.toBeInTheDocument();
  });

  it('muestra errores y mantiene el formulario de edición', async () => {
    mocks.put.mockRejectedValueOnce(new Error('No se pudo guardar'));
    render(<MechanicsPage />);
    fireEvent.click(await screen.findByRole('button', { name: 'Editar Luis' }));
    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));
    expect(await screen.findByText('Error: No se pudo guardar')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Guardar' })).toBeInTheDocument();
  });

  it('no ofrece desactivación para mecánicos inactivos', async () => {
    mocks.get.mockResolvedValueOnce({ data: [{ ...mechanic, active: false }] });
    render(<MechanicsPage />);
    expect(await screen.findByText('Inactivo')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Desactivar/ })).not.toBeInTheDocument();
  });

  it('muestra errores al fallar la desactivación sin volver a cargar', async () => {
    vi.spyOn(window, 'confirm').mockReturnValue(true);
    mocks.patch.mockRejectedValueOnce(new Error('No se pudo desactivar'));
    render(<CustomersPage />);
    fireEvent.click(await screen.findByRole('button', { name: /Desactivar Ana/ }));
    expect(await screen.findByText('Error: No se pudo desactivar')).toBeInTheDocument();
    expect(mocks.get).toHaveBeenCalledTimes(1);
  });
});
