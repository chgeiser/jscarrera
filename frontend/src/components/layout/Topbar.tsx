import React, { useState } from 'react';
import { LogOut, User, Moon, Sun } from 'lucide-react';
import { useAuth } from '../../context/AuthContext';
import { useTheme } from '../../hooks/useTheme';

export const Topbar: React.FC = () => {
  const { user, logout } = useAuth();
  const { isDark, toggleTheme } = useTheme();
  const [showMenu, setShowMenu] = useState(false);

  const handleLogout = async () => {
    await logout();
    window.location.href = '/login';
  };

  return (
    <div className="flex-1 min-w-0 py-3 flex justify-between items-center">
      <p className="hidden sm:block text-sm font-medium text-gray-500 dark:text-gray-400">Panel de gestión</p>

      <div className="flex items-center gap-4">
        <button
          onClick={toggleTheme}
          className="inline-flex h-11 w-11 items-center justify-center border-0 bg-transparent cursor-pointer rounded-lg hover:bg-gray-100 dark:hover:bg-gray-700 transition"
          title={isDark ? 'Cambiar a tema claro' : 'Cambiar a tema oscuro'}
          aria-label={isDark ? 'Cambiar a tema claro' : 'Cambiar a tema oscuro'}
        >
          {isDark ? <Sun size={20} /> : <Moon size={20} />}
        </button>

        <div className="relative">
          <button
            onClick={() => setShowMenu(!showMenu)}
            className="flex items-center gap-3 p-2 border-0 bg-transparent cursor-pointer rounded-lg hover:bg-gray-100 dark:hover:bg-gray-700 transition"
            aria-label="Menú de usuario"
            aria-expanded={showMenu}
          >
            <div className="w-9 h-9 bg-blue-600 rounded-full flex items-center justify-center">
              <User size={16} className="text-white" />
            </div>
            <div className="text-left">
              <p className="text-sm font-medium text-gray-900 dark:text-white">
                {user?.username}
              </p>
              <p className="text-xs text-gray-500 dark:text-gray-400">{user?.role}</p>
            </div>
          </button>

          {showMenu && (
            <div className="absolute right-0 mt-2 w-48 bg-white dark:bg-gray-700 rounded-lg shadow-lg z-50">
              <div className="p-4 border-b border-gray-200 dark:border-gray-600">
                <p className="text-sm text-gray-600 dark:text-gray-300">{user?.email}</p>
              </div>
              <button
                onClick={handleLogout}
                className="w-full text-left px-4 py-2 border-0 bg-transparent cursor-pointer text-red-600 dark:text-red-400 hover:bg-red-50 dark:hover:bg-red-900/30 flex items-center gap-2 transition"
              >
                <LogOut size={16} />
                Cerrar sesión
              </button>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
