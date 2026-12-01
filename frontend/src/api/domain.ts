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

export interface WorkOrderPart {
  id: number;
  itemId: number;
  partId?: number;
  description: string;
  quantity: number;
  salePrice: number;
  publicVisible: boolean;
}

export interface WorkOrderItem {
  id: number;
  serviceId?: number;
  mechanicId?: number;
  description: string;
  laborPrice: number;
  publicVisible: boolean;
  parts: WorkOrderPart[];
}

export interface WorkOrderMechanic {
  mechanicId: number;
  fullName: string;
  hoursWorked: number;
  activity?: string;
  commissionAmount: number;
}

export interface WorkOrderDetail {
  order: WorkOrderSummary;
  entryMileage?: number;
  customerComplaint?: string;
  discount: number;
  taxRate: number;
  laborTotal: number;
  partsTotal: number;
  items: WorkOrderItem[];
  mechanics: WorkOrderMechanic[];
  history: { from?: WorkOrderStatus; to: WorkOrderStatus; changedAt: string; comment?: string }[];
  nextStatuses: WorkOrderStatus[];
}

export interface Category { id: number; name: string; active: boolean }
export interface CatalogService { id: number; categoryId: number; code: string; name: string; laborPrice: number; estimatedMinutes: number; active: boolean }
export interface SparePart { id: number; sku: string; name: string; brand?: string; unitCost: number; unitPrice: number; stock: number; minStock: number; lowStock: boolean; active: boolean }
export interface Mechanic { id: number; rut: string; fullName: string; specialty?: string; commissionPct: number; hourlyCost: number; active: boolean }
export interface Attachment { id: number; stage?: string; fileName: string; mimeType: string; sizeBytes: number; publicVisible: boolean }
export interface Diagnosis { id: number; symptoms?: string; findings?: string; obdCodes: string[]; publicVisible: boolean }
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
  addItem: (id: number, body: { description: string; laborPrice?: number; serviceId?: number; mechanicId?: number }) =>
    api.post<WorkOrderDetail>(`/work-orders/${id}/items`, body).then((r) => r.data),
  removeItem: (id: number, itemId: number) =>
    api.delete<WorkOrderDetail>(`/work-orders/${id}/items/${itemId}`).then((r) => r.data),
  addPart: (id: number, itemId: number, body: { partId?: number; description?: string; quantity: number; salePrice?: number }) =>
    api.post<WorkOrderDetail>(`/work-orders/${id}/items/${itemId}/parts`, body).then((r) => r.data),
  removePart: (id: number, itemId: number, lineId: number) =>
    api.delete<WorkOrderDetail>(`/work-orders/${id}/items/${itemId}/parts/${lineId}`).then((r) => r.data),
  assignMechanic: (id: number, mechanicId: number, body: { hoursWorked?: number; activity?: string }) =>
    api.put<WorkOrderDetail>(`/work-orders/${id}/mechanics/${mechanicId}`, body).then((r) => r.data),
  unassignMechanic: (id: number, mechanicId: number) =>
    api.delete<WorkOrderDetail>(`/work-orders/${id}/mechanics/${mechanicId}`).then((r) => r.data),
  attachments: (id: number) => api.get<Attachment[]>(`/work-orders/${id}/attachments`).then((r) => r.data),
  upload: (id: number, file: File, stage: string) => {
    const form = new FormData();
    form.append('file', file);
    if (stage) form.append('stage', stage);
    return api.post<Attachment>(`/work-orders/${id}/attachments`, form).then((r) => r.data);
  },
  deleteAttachment: (id: number, attId: number) => api.delete(`/work-orders/${id}/attachments/${attId}`),
  openBlob: async (url: string) => {
    const r = await api.get<Blob>(url, { responseType: 'blob' });
    window.open(URL.createObjectURL(r.data), '_blank');
  },
  diagnoses: (id: number) => api.get<Diagnosis[]>(`/work-orders/${id}/diagnoses`).then((r) => r.data),
  addDiagnosis: (id: number, body: { symptoms?: string; findings?: string }) =>
    api.post<Diagnosis>(`/work-orders/${id}/diagnoses`, body).then((r) => r.data),
};

export const catalogApi = {
  categories: () => api.get<Category[]>('/catalog/categories').then((r) => r.data),
  createCategory: (name: string) => api.post<Category>('/catalog/categories', { name }).then((r) => r.data),
  services: (q = '') => api.get<Page<CatalogService>>('/catalog/services', { params: { q, size: 100 } }).then((r) => r.data),
  createService: (body: { categoryId: number; code: string; name: string; laborPrice: number; estimatedMinutes: number }) =>
    api.post<CatalogService>('/catalog/services', body).then((r) => r.data),
  parts: (q = '', lowStock = false) =>
    api.get<Page<SparePart>>('/catalog/parts', { params: { q, lowStock, size: 100 } }).then((r) => r.data),
  createPart: (body: { sku: string; name: string; brand?: string; unitCost: number; unitPrice: number; minStock: number }) =>
    api.post<SparePart>('/catalog/parts', body).then((r) => r.data),
  moveStock: (id: number, body: { type: 'IN' | 'OUT' | 'ADJUST'; quantity: number; reason?: string }) =>
    api.post<SparePart>(`/catalog/parts/${id}/movements`, body).then((r) => r.data),
};

export const mechanicsApi = {
  list: (activeOnly = true) => api.get<Mechanic[]>('/mechanics', { params: { activeOnly } }).then((r) => r.data),
  create: (body: { rut: string; fullName: string; specialty?: string; hourlyCost: number; commissionPct: number }) =>
    api.post<Mechanic>('/mechanics', body).then((r) => r.data),
};
