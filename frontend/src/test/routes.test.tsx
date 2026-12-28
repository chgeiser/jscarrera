import { cleanup, render, screen } from '@testing-library/react';
import type { AxiosResponse } from 'axios';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { MemoryRouter } from 'react-router-dom';
import App from '../App';
import { apiClient } from '../api/client';

const vehicle = {
  plate: 'ABCD12',
  brand: 'Toyota',
  model: 'Corolla',
  year: 2020,
  fuelType: 'Gasolina',
  currentKm: 25000,
  currentStatus: null,
  workHistory: [],
  nextMaintenance: null,
  attachments: [],
};

const renderPortal = () => render(<MemoryRouter initialEntries={['/qr/test-id']}><App /></MemoryRouter>);

afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
});

describe('Ruta del portal QR', () => {
  it('muestra la carga mientras espera la respuesta', () => {
    vi.spyOn(apiClient, 'get').mockImplementation(() => new Promise<AxiosResponse>(() => {}));
    renderPortal();
    expect(screen.getByText('Cargando historial del vehículo...')).toBeInTheDocument();
    expect(apiClient.get).toHaveBeenCalledWith('/public/v1/vehicle/test-id');
  });

  it('muestra los datos del vehículo', async () => {
    vi.spyOn(apiClient, 'get').mockResolvedValue({ data: vehicle } as AxiosResponse);
    renderPortal();
    expect(await screen.findByText('Toyota Corolla')).toBeInTheDocument();
    expect(screen.getByText('ABCD12')).toBeInTheDocument();
  });

  it('explica un QR no encontrado', async () => {
    vi.spyOn(apiClient, 'get').mockRejectedValue({ response: { status: 404 } });
    renderPortal();
    expect(await screen.findByText(/Vehículo no encontrado/)).toBeInTheDocument();
  });

  it('informa un fallo de red', async () => {
    vi.spyOn(apiClient, 'get').mockRejectedValue(new Error('Network error'));
    renderPortal();
    expect(await screen.findByText('Error al cargar el historial del vehículo.')).toBeInTheDocument();
  });
});
