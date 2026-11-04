import { useEffect, useState } from 'react';
import { fetchHealth } from '../api/client';

// Placeholder del panel administrativo; Fase 2 agrega login, layout y permisos.
export default function AppHome() {
  const [status, setStatus] = useState('comprobando…');

  useEffect(() => {
    fetchHealth()
      .then((h) => setStatus(h.status))
      .catch(() => setStatus('sin conexión'));
  }, []);

  return (
    <main className="p-6">
      <h1 className="text-xl font-bold">Panel de gestión · JS Carrera</h1>
      <p>
        Estado del servidor: <strong data-testid="health">{status}</strong>
      </p>
    </main>
  );
}
