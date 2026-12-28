import React, { useRef, useState } from 'react';
import { Sidebar, TopbarMenuButton } from './Sidebar';
import { Topbar } from './Topbar';

interface LayoutProps {
  children: React.ReactNode;
}

export const Layout: React.FC<LayoutProps> = ({ children }) => {
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const menuButtonRef = useRef<HTMLButtonElement>(null);
  const closeSidebar = () => {
    setSidebarOpen(false);
    if (sidebarOpen) menuButtonRef.current?.focus();
  };

  return (
    <div className="flex h-screen bg-gray-50 text-gray-900 dark:bg-gray-900 dark:text-gray-100">
      <Sidebar isOpen={sidebarOpen} onClose={closeSidebar} />

      <div className="min-w-0 flex-1 flex flex-col overflow-hidden">
        <div className="bg-white dark:bg-gray-800 border-b border-gray-200 dark:border-gray-700 px-4 sm:px-6 flex items-center">
          <TopbarMenuButton onClick={() => setSidebarOpen(!sidebarOpen)} buttonRef={menuButtonRef} isOpen={sidebarOpen} />
          <Topbar />
        </div>

        <main className="flex-1 overflow-auto">
          <div className="p-4 sm:p-6 lg:p-8">{children}</div>
        </main>
      </div>
    </div>
  );
};
