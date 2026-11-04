import { useParams } from 'react-router-dom';

// Se implementa en la Fase 5 (portal público mediante QR).
export default function QrPortal() {
  const { publicId } = useParams();
  return (
    <main className="p-6">
      <h1 className="text-xl font-bold">Historial del vehículo</h1>
      <p data-testid="qr-id">{publicId}</p>
    </main>
  );
}
