import axios from 'axios';
import { LoginRequest, LoginResponse } from '../types/auth';

// Create a separate API client for auth that points to /api without /v1
export const authApi = axios.create({
  baseURL: '/api',
  timeout: 15000,
  withCredentials: true,
});

// Add interceptor to include authorization token
authApi.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('accessToken');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => Promise.reject(error)
);

export const authService = {
  login: async (credentials: LoginRequest): Promise<LoginResponse> => {
    const response = await authApi.post<LoginResponse>('/auth/login', credentials);
    const { accessToken, permissions } = response.data;
    
    localStorage.setItem('accessToken', accessToken);
    localStorage.setItem('permissions', JSON.stringify(permissions));
    
    return response.data;
  },

  logout: async (): Promise<void> => {
    await authApi.post('/auth/logout');
    localStorage.removeItem('accessToken');
    localStorage.removeItem('permissions');
    localStorage.removeItem('user');
  },

  refreshToken: async (token: string): Promise<LoginResponse> => {
    const response = await authApi.post<LoginResponse>('/auth/refresh', null, {
      headers: {
        Authorization: `Bearer ${token}`,
      },
    });
    
    const { accessToken, permissions } = response.data;
    localStorage.setItem('accessToken', accessToken);
    localStorage.setItem('permissions', JSON.stringify(permissions));
    
    return response.data;
  },

  getCurrentUser: async () => {
    const response = await authApi.get('/auth/me');
    return response.data;
  },
};
