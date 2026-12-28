import { act, cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { VehiclesPage } from '../pages/vehicles/VehiclesPage';
import { customersApi, vehicleCatalogApi, vehiclesApi } from '../api/domain';

vi.mock('../hooks/usePermissions', () => ({
  usePermissions: () => ({ hasPermission: () => true }),
}));

afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
});

describe('Datos adicionales del vehículo', () => {
  it('envía los datos y los muestra al recargar la lista', async () => {
    const vehicle = {
      id: 1, customerId: 1, plate: 'ABCD12', brand: 'Toyota', model: 'Yaris',
      mileage: 0, active: true, displacement: '1.5 L', color: 'Rojo',
      fuel: 'Gasolina', engineNumber: 'MOTOR123', vin: 'CHASIS123',
    };
    vi.spyOn(customersApi, 'list').mockResolvedValue({ content: [{ id: 1, rut: '1', firstName: 'Ana', lastName: 'Pérez', active: true }], totalElements: 1, totalPages: 1, number: 0 });
    vi.spyOn(vehicleCatalogApi, 'brands').mockResolvedValue([{ id: 1, name: 'Toyota', active: true }]);
    vi.spyOn(vehicleCatalogApi, 'models').mockResolvedValue([{ id: 2, name: 'Yaris', active: true }]);
    vi.spyOn(vehiclesApi, 'list')
      .mockResolvedValueOnce({ content: [], totalElements: 0, totalPages: 0, number: 0 })
      .mockResolvedValue({ content: [vehicle], totalElements: 1, totalPages: 1, number: 0 });
    const create = vi.spyOn(vehiclesApi, 'create').mockResolvedValue(vehicle);

    render(<VehiclesPage />);
    fireEvent.change(await screen.findByDisplayValue('Cliente…'), { target: { value: '1' } });
    fireEvent.change(screen.getByPlaceholderText('Patente'), { target: { value: 'ABCD12' } });
    fireEvent.change(screen.getByDisplayValue('Marca…'), { target: { value: 'Toyota' } });
    await screen.findByRole('option', { name: 'Yaris' });
    fireEvent.change(screen.getByDisplayValue('Modelo…'), { target: { value: 'Yaris' } });
    for (const [label, value] of Object.entries({
      Cilindrada: '1.5 L', Color: 'Rojo', Combustible: 'Gasolina',
      'Nro. Motor': 'MOTOR123', 'Nro. Chasis': 'CHASIS123',
    })) {
      fireEvent.change(screen.getByLabelText(label), { target: { value } });
    }
    fireEvent.click(screen.getByRole('button', { name: 'Agregar' }));
    await waitFor(() => expect(create).toHaveBeenCalledWith(expect.objectContaining({
      displacement: '1.5 L', color: 'Rojo', fuel: 'Gasolina', engineNumber: 'MOTOR123', vin: 'CHASIS123',
    })));
    const row = (await screen.findByText('ABCD12')).closest('tr');
    expect(row).not.toBeNull();
    expect(within(row!).getByText('Rojo')).toBeInTheDocument();
    expect(within(row!).getByText('CHASIS123')).toBeInTheDocument();
    expect(screen.getByLabelText('Color')).toHaveValue('');
  });

  it('edita sin perder datos no mostrados y desactiva solo tras confirmar', async () => {
    const vehicle = {
      id: 1, customerId: 1, plate: 'ABCD12', brand: 'Toyota', model: 'Yaris',
      mileage: 100, active: true, color: 'Rojo', version: 'XS', notes: 'Mantención',
      transmission: 'Manual', vehicleType: 'Sedán',
    };
    vi.spyOn(customersApi, 'list').mockResolvedValue({ content: [{ id: 1, rut: '1', firstName: 'Ana', lastName: 'Pérez', active: true }], totalElements: 1, totalPages: 1, number: 0 });
    vi.spyOn(vehicleCatalogApi, 'brands').mockResolvedValue([{ id: 1, name: 'Toyota', active: true }]);
    vi.spyOn(vehicleCatalogApi, 'models').mockResolvedValue([{ id: 2, name: 'Yaris', active: true }]);
    vi.spyOn(vehiclesApi, 'list').mockResolvedValue({ content: [vehicle], totalElements: 1, totalPages: 1, number: 0 });
    const update = vi.spyOn(vehiclesApi, 'update').mockResolvedValue(vehicle);
    const setActive = vi.spyOn(vehiclesApi, 'setActive').mockResolvedValue({ ...vehicle, active: false });
    const confirm = vi.spyOn(window, 'confirm').mockReturnValueOnce(false).mockReturnValueOnce(true);

    render(<VehiclesPage />);
    fireEvent.click(await screen.findByRole('button', { name: 'Editar ABCD12' }));
    await screen.findByRole('option', { name: 'Yaris' });
    fireEvent.change(screen.getByLabelText('Color'), { target: { value: 'Azul' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar cambios' }));
    await waitFor(() => expect(update).toHaveBeenCalledWith(1, expect.objectContaining({
      color: 'Azul', version: 'XS', notes: 'Mantención', transmission: 'Manual', vehicleType: 'Sedán',
    })));
    fireEvent.click(screen.getByRole('button', { name: 'Desactivar ABCD12' }));
    expect(setActive).not.toHaveBeenCalled();
    fireEvent.click(screen.getByRole('button', { name: 'Desactivar ABCD12' }));
    await waitFor(() => expect(setActive).toHaveBeenCalledWith(1, false));
    expect(confirm).toHaveBeenCalledTimes(2);
  });

  it('ignora modelos de una marca seleccionada anteriormente', async () => {
    let resolveToyota!: (items: { id: number; name: string; active: boolean }[]) => void;
    vi.spyOn(customersApi, 'list').mockResolvedValue({ content: [], totalElements: 0, totalPages: 0, number: 0 });
    vi.spyOn(vehicleCatalogApi, 'brands').mockResolvedValue([
      { id: 1, name: 'Toyota', active: true }, { id: 2, name: 'Honda', active: true },
    ]);
    vi.spyOn(vehicleCatalogApi, 'models').mockImplementation((id) =>
      id === 1 ? new Promise((resolve) => { resolveToyota = resolve; })
        : Promise.resolve([{ id: 2, name: 'Civic', active: true }]));
    vi.spyOn(vehiclesApi, 'list').mockResolvedValue({ content: [], totalElements: 0, totalPages: 0, number: 0 });

    render(<VehiclesPage />);
    await screen.findByRole('option', { name: 'Toyota' });
    fireEvent.change(screen.getByDisplayValue('Marca…'), { target: { value: 'Toyota' } });
    fireEvent.change(screen.getByDisplayValue('Toyota'), { target: { value: 'Honda' } });
    await screen.findByRole('option', { name: 'Civic' });
    await act(async () => { resolveToyota([{ id: 1, name: 'Yaris', active: true }]); });
    expect(screen.queryByRole('option', { name: 'Yaris' })).not.toBeInTheDocument();
    expect(screen.getByRole('option', { name: 'Civic' })).toBeInTheDocument();
  });

  it('bloquea nuevas ediciones mientras guarda', async () => {
    const vehicle = { id: 1, customerId: 1, plate: 'ABCD12', brand: 'Toyota', model: 'Yaris', mileage: 0, active: true };
    vi.spyOn(customersApi, 'list').mockResolvedValue({ content: [{ id: 1, rut: '1', firstName: 'Ana', lastName: 'Pérez', active: true }], totalElements: 1, totalPages: 1, number: 0 });
    vi.spyOn(vehicleCatalogApi, 'brands').mockResolvedValue([{ id: 1, name: 'Toyota', active: true }]);
    vi.spyOn(vehicleCatalogApi, 'models').mockResolvedValue([{ id: 2, name: 'Yaris', active: true }]);
    vi.spyOn(vehiclesApi, 'list').mockResolvedValue({ content: [vehicle], totalElements: 1, totalPages: 1, number: 0 });
    vi.spyOn(vehiclesApi, 'update').mockImplementation(() => new Promise(() => {}));

    render(<VehiclesPage />);
    fireEvent.click(await screen.findByRole('button', { name: 'Editar ABCD12' }));
    await screen.findByRole('option', { name: 'Yaris' });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar cambios' }));
    expect(await screen.findByRole('button', { name: 'Editar ABCD12' })).toBeDisabled();
    expect(screen.getByLabelText('Color')).toBeDisabled();
  });
});
