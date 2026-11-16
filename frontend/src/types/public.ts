/**
 * Tipos TypeScript para el portal público QR.
 * DTOs que nunca exponen: RUT, nombre, teléfono, email, precios, costos, márgenes.
 */

export interface PublicVehicleDto {
  plate: string;
  brand: string;
  model: string;
  year: number;
  fuelType: string;
  currentKm: number;
  currentStatus: VehicleStatusDto;
  lastUpdated: string;
  workHistory: WorkOrderSummaryDto[];
  nextMaintenance: MaintenanceScheduleDto | null;
  attachments: PublicAttachmentDto[];
}

export interface VehicleStatusDto {
  currentOrderStatus: string;
  description: string;
  statusChangedAt: string;
  estimatedDelivery: string;
}

export interface WorkOrderSummaryDto {
  orderNumber: string;
  status: string;
  entryDate: string;
  completedDate: string | null;
  workItems: string[];
  publicNotes: string;
}

export interface MaintenanceScheduleDto {
  dueDate: string;
  dueKm: number;
  serviceType: string;
  description: string;
}

export interface PublicAttachmentDto {
  filename: string;
  mimeType: string;
  url: string;
  stage: 'ANTES' | 'DURANTE' | 'DESPUES';
}
