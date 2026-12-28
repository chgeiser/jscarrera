import React, { useEffect, useRef } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { 
  LayoutDashboard, 
  Users, 
  BarChart3,
  Car,
  UserSquare,
  Package,
  Wrench,
  Wallet,
  FileText,
  Tags,
  Menu,
  X
} from 'lucide-react';
import { usePermissions } from '../../hooks/usePermissions';

interface SidebarProps {
  isOpen: boolean;
  onClose: () => void;
}

interface MenuItem {
  icon: React.ReactNode;
  label: string;
  path: string;
  permission?: string;
}

export const Sidebar: React.FC<SidebarProps> = ({ isOpen, onClose }) => {
  const navigate = useNavigate();
  const location = useLocation();
  const { hasPermission } = usePermissions();
  const closeButtonRef = useRef<HTMLButtonElement>(null);

  const menuItems: MenuItem[] = [
    {
      icon: <LayoutDashboard size={20} />,
      label: 'Dashboard',
      path: '/dashboard',
    },
    {
      icon: <BarChart3 size={20} />,
      label: 'Órdenes de Servicio',
      path: '/orders',
      permission: 'ORDER_READ_ALL',
    },
    {
      icon: <UserSquare size={20} />,
      label: 'Clientes',
      path: '/customers',
      permission: 'CUSTOMER_READ',
    },
    {
      icon: <Car size={20} />,
      label: 'Vehículos',
      path: '/vehicles',
      permission: 'VEHICLE_READ',
    },
    {
      icon: <Tags size={20} />,
      label: 'Marcas y modelos',
      path: '/vehicles/catalog',
      permission: 'CATALOG_MANAGE',
    },
    {
      icon: <Package size={20} />,
      label: 'Catálogo e inventario',
      path: '/catalog',
      permission: 'CATALOG_MANAGE',
    },
    {
      icon: <Wrench size={20} />,
      label: 'Mecánicos',
      path: '/mechanics',
      permission: 'MECHANIC_MANAGE',
    },
    {
      icon: <Wallet size={20} />,
      label: 'Finanzas',
      path: '/finance',
      permission: 'FINANCE_READ',
    },
    {
      icon: <FileText size={20} />,
      label: 'Reportes',
      path: '/reports',
      permission: 'REPORT_READ',
    },
    {
      icon: <Users size={20} />,
      label: 'Usuarios',
      path: '/admin/users',
      permission: 'USER_MANAGE',
    },
  ];

  useEffect(() => {
    if (!isOpen) return;
    closeButtonRef.current?.focus();
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') onClose();
    };
    document.addEventListener('keydown', handleKeyDown);
    return () => document.removeEventListener('keydown', handleKeyDown);
  }, [isOpen, onClose]);

  const visibleItems = menuItems.filter(
    (item) => !item.permission || hasPermission(item.permission)
  );

  const handleNavigation = (path: string) => {
    navigate(path);
    onClose();
  };

  return (
    <>
      {isOpen && (
        <div
          className="fixed inset-0 bg-black bg-opacity-50 z-40 lg:hidden"
          onClick={onClose}
        />
      )}

      <div
        className={`fixed lg:relative left-0 top-0 h-screen w-64 shrink-0 overflow-y-auto bg-gray-900 dark:bg-gray-950 text-white transform transition-transform duration-300 z-50 ${
          isOpen ? 'translate-x-0' : 'hidden lg:block lg:translate-x-0'
        }`}
      >
        <div className="px-6 py-6 border-b border-gray-700">
          <div className="flex justify-between items-center">
            <div>
              <p className="text-lg font-bold tracking-tight">JS Carrera</p>
              <p className="text-xs text-gray-400 mt-1">Gestión de taller</p>
            </div>
            <button ref={closeButtonRef} onClick={onClose} className="lg:hidden inline-flex h-11 w-11 items-center justify-center border-0 bg-transparent cursor-pointer rounded-lg hover:bg-gray-800" aria-label="Cerrar menú">
              <X size={20} />
            </button>
          </div>
        </div>

        <nav className="mt-6 space-y-1 px-3 pb-6" aria-label="Navegación principal">
          {visibleItems.map((item) => (
            <button
              key={item.path}
              onClick={() => handleNavigation(item.path)}
              aria-current={location.pathname === item.path ? 'page' : undefined}
              className={`w-full text-left px-4 py-3 border-0 cursor-pointer rounded-md flex items-center gap-3 text-sm font-medium transition ${
                location.pathname === item.path
                  ? 'bg-blue-600 text-white'
                  : 'bg-transparent text-gray-300 hover:bg-gray-800'
              }`}
            >
              {item.icon}
              <span>{item.label}</span>
            </button>
          ))}
        </nav>
      </div>
    </>
  );
};

export const TopbarMenuButton: React.FC<{ onClick: () => void; buttonRef: React.RefObject<HTMLButtonElement>; isOpen: boolean }> = ({ onClick, buttonRef, isOpen }) => {
  return (
    <button
      onClick={onClick}
      ref={buttonRef}
      className="lg:hidden inline-flex h-11 w-11 items-center justify-center border-0 bg-transparent cursor-pointer hover:bg-gray-100 dark:hover:bg-gray-700 rounded-lg"
      aria-label="Abrir menú"
      aria-expanded={isOpen}
    >
      <Menu size={20} />
    </button>
  );
};
