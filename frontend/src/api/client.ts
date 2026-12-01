import axios from 'axios';

// Cliente único hacia el backend. En desarrollo Vite redirige /api; en producción lo hace Nginx.
export const api = axios.create({
  baseURL: '/api/v1',
  timeout: 15000,
  withCredentials: true,
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

// Sesión vencida (el access token dura 15 min): limpiar y volver al login.
api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (axios.isAxiosError(error) && error.response?.status === 401 && localStorage.getItem('accessToken')) {
      ['accessToken', 'permissions', 'user'].forEach((k) => localStorage.removeItem(k));
      window.location.assign('/login');
    }
    return Promise.reject(error);
  },
);

// Cliente para endpoints públicos (sin /api/v1 prefix)
export const apiClient = axios.create({
  baseURL: '/',
  timeout: 15000,
  withCredentials: false,
});

export interface HealthInfo {
  status: string;
}

export async function fetchHealth(): Promise<HealthInfo> {
  const { data } = await axios.get<HealthInfo>('/api/actuator/health');
  return data;
}
