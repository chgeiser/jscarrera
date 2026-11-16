import { useParams } from 'react-router-dom';
import { useEffect, useState } from 'react';
import { AlertCircle, Loader } from 'lucide-react';
import VehicleDetailsCard from '../components/public/VehicleDetailsCard';
import WorkHistoryTimeline from '../components/public/WorkHistoryTimeline';
import MaintenanceSchedule from '../components/public/MaintenanceSchedule';
import PublicAttachments from '../components/public/PublicAttachments';
import { type PublicVehicleDto } from '../types/public';
import { apiClient } from '../api/client';

export default function QrPortal() {
  const { publicId } = useParams<{ publicId: string }>();
  const [vehicle, setVehicle] = useState<PublicVehicleDto | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (!publicId) {
      setError('Token QR inválido');
      setLoading(false);
      return;
    }

    const fetchVehicle = async () => {
      try {
        const response = await apiClient.get<PublicVehicleDto>(
          `/public/v1/vehicle/${publicId}`
        );
        setVehicle(response.data);
      } catch (err) {
        if ((err as any)?.response?.status === 404) {
          setError('Vehículo no encontrado. El código QR puede ser inválido o estar desactivado.');
        } else {
          setError('Error al cargar el historial del vehículo.');
        }
      } finally {
        setLoading(false);
      }
    };

    fetchVehicle();
  }, [publicId]);

  if (loading) {
    return (
      <main className="min-h-screen flex items-center justify-center bg-gradient-to-br from-slate-50 to-slate-100">
        <div className="flex flex-col items-center gap-4">
          <Loader className="w-8 h-8 animate-spin text-blue-600" />
          <p className="text-gray-600">Cargando historial del vehículo...</p>
        </div>
      </main>
    );
  }

  if (error || !vehicle) {
    return (
      <main className="min-h-screen flex items-center justify-center bg-gradient-to-br from-slate-50 to-slate-100 p-4">
        <div className="max-w-md w-full bg-white rounded-lg shadow-lg p-6">
          <div className="flex items-center gap-3 mb-4">
            <AlertCircle className="w-6 h-6 text-red-500" />
            <h2 className="text-lg font-bold text-gray-900">No se puede acceder</h2>
          </div>
          <p className="text-gray-700 mb-4">{error}</p>
          <p className="text-sm text-gray-500">
            Si cree que esto es un error, verifique el código QR e intente nuevamente.
          </p>
        </div>
      </main>
    );
  }

  return (
    <main className="min-h-screen bg-gradient-to-br from-slate-50 to-slate-100">
      {/* Header */}
      <header className="bg-white border-b border-gray-200">
        <div className="max-w-4xl mx-auto px-4 py-6">
          <h1 className="text-3xl font-bold text-gray-900">Historial del Vehículo</h1>
          <p className="text-gray-600 mt-2">Información pública compartida mediante QR</p>
        </div>
      </header>

      {/* Content */}
      <div className="max-w-4xl mx-auto px-4 py-8 space-y-6">
        {/* Detalles del vehículo */}
        <VehicleDetailsCard vehicle={vehicle} />

        {/* Estado actual */}
        {vehicle.currentStatus && (
          <div className="bg-white rounded-lg shadow-md p-6">
            <h2 className="text-xl font-bold text-gray-900 mb-4">Estado Actual</h2>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div>
                <p className="text-sm text-gray-600">Estado de la orden</p>
                <p className="text-lg font-semibold text-gray-900">
                  {vehicle.currentStatus.currentOrderStatus}
                </p>
              </div>
              <div>
                <p className="text-sm text-gray-600">Última actualización</p>
                <p className="text-lg font-semibold text-gray-900">
                  {new Date(vehicle.currentStatus.statusChangedAt).toLocaleDateString('es-CL')}
                </p>
              </div>
              <div className="md:col-span-2">
                <p className="text-sm text-gray-600">Descripción</p>
                <p className="text-gray-900 mt-1">{vehicle.currentStatus.description}</p>
              </div>
              {vehicle.currentStatus.estimatedDelivery && (
                <div className="md:col-span-2">
                  <p className="text-sm text-gray-600">Entrega estimada</p>
                  <p className="text-gray-900 font-semibold">
                    {vehicle.currentStatus.estimatedDelivery}
                  </p>
                </div>
              )}
            </div>
          </div>
        )}

        {/* Historial de trabajos */}
        {vehicle.workHistory && vehicle.workHistory.length > 0 && (
          <WorkHistoryTimeline workHistory={vehicle.workHistory} />
        )}

        {/* Próxima mantención */}
        {vehicle.nextMaintenance && (
          <MaintenanceSchedule maintenance={vehicle.nextMaintenance} />
        )}

        {/* Adjuntos públicos */}
        {vehicle.attachments && vehicle.attachments.length > 0 && (
          <PublicAttachments attachments={vehicle.attachments} />
        )}
      </div>

      {/* Footer */}
      <footer className="bg-white border-t border-gray-200 mt-12 py-6">
        <div className="max-w-4xl mx-auto px-4 text-center text-sm text-gray-600">
          <p>© 2024 JS Carrera. Portal público de historial de vehículos.</p>
          <p className="mt-2">
            <span className="inline-block w-2 h-2 bg-green-500 rounded-full mr-2"></span>
            Esta información se actualiza automáticamente.
          </p>
        </div>
      </footer>
    </main>
  );
}
