import { api } from './client';

export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
}

export interface Customer {
  id: number;
  rut: string;
  firstName: string;
  lastName: string;
  email?: string;
  phone?: string;
  active: boolean;
}

export interface Vehicle {
  id: number;
  customerId: number;
  plate: string;
  brand: string;
  model: string;
  year?: number;
  vin?: string;
  fuel?: string;
  mileage: number;
  active: boolean;
}

export type WorkOrderStatus =
  | 'RECEIVED' | 'PENDING_DIAGNOSIS' | 'IN_DIAGNOSIS' | 'AWAITING_APPROVAL' | 'AWAITING_PARTS'
  | 'IN_REPAIR' | 'IN_TESTING' | 'FINISHED' | 'DELIVERED' | 'CANCELLED';

export interface WorkOrderSummary {
  id: number;
  number: number;
  customerId: number;
  vehicleId: number;
  status: WorkOrderStatus;
  statusLabel: string;
  entryAt: string;
  totalBilled: number;
}

export interface WorkOrderItem {
  id: number;
  description: string;
  laborPrice: number;
  publicVisible: boolean;
}

export interface WorkOrderDetail {
  order: WorkOrderSummary;
  entryMileage?: number;
  customerComplaint?: string;
  items: WorkOrderItem[];
  history: { from?: WorkOrderStatus; to: WorkOrderStatus; changedAt: string; comment?: string }[];
  nextStatuses: WorkOrderStatus[];
}

export const customersApi = {
  list: (q = '') => api.get<Page<Customer>>('/customers', { params: { q, size: 50 } }).then((r) => r.data),
  create: (body: Partial<Customer>) => api.post<Customer>('/customers', body).then((r) => r.data),
};

export const vehiclesApi = {
  list: (q = '', customerId?: number) =>
    api.get<Page<Vehicle>>('/vehicles', { params: { q, customerId, size: 50 } }).then((r) => r.data),
  create: (body: Partial<Vehicle>) => api.post<Vehicle>('/vehicles', body).then((r) => r.data),
};

export const workOrdersApi = {
  list: (status?: WorkOrderStatus) =>
    api.get<Page<WorkOrderSummary>>('/work-orders', { params: { status, size: 50 } }).then((r) => r.data),
  get: (id: number) => api.get<WorkOrderDetail>(`/work-orders/${id}`).then((r) => r.data),
  create: (body: { customerId: number; vehicleId: number; entryMileage?: number; customerComplaint?: string }) =>
    api.post<WorkOrderDetail>('/work-orders', body).then((r) => r.data),
  changeStatus: (id: number, status: WorkOrderStatus, comment?: string) =>
    api.post<WorkOrderDetail>(`/work-orders/${id}/status`, { status, comment }).then((r) => r.data),
  addItem: (id: number, body: { description: string; laborPrice: number }) =>
    api.post<WorkOrderDetail>(`/work-orders/${id}/items`, body).then((r) => r.data),
};