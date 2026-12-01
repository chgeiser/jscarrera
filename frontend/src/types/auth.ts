/**
 * Authentication types for the application
 */

export interface User {
  id: number;
  username: string;
  fullName?: string;
  email: string;
  role: string;
  active: boolean;
}

export interface Role {
  id: number;
  code: string;
  name: string;
  description?: string;
}

export interface Permission {
  id: number;
  code: string;
  name: string;
  description?: string;
}

export interface LoginRequest {
  username: string;
  password: string;
}

export interface LoginResponse {
  accessToken: string;
  user: User;
  permissions: string[];
}

export interface AuthContextType {
  user: User | null;
  permissions: string[];
  isAuthenticated: boolean;
  isLoading: boolean;
  login: (username: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
  refreshToken: (token: string) => Promise<LoginResponse>;
}
