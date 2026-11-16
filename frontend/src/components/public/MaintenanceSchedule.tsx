import { Calendar, Zap } from 'lucide-react';
import { type MaintenanceScheduleDto } from '../../types/public';

interface MaintenanceScheduleProps {
  maintenance: MaintenanceScheduleDto;
}

export default function MaintenanceSchedule({ maintenance }: MaintenanceScheduleProps) {
  const daysUntil = Math.ceil(
    (new Date(maintenance.dueDate).getTime() - new Date().getTime()) / (1000 * 60 * 60 * 24)
  );

  const isOverdue = daysUntil < 0;
  const isSoon = daysUntil <= 7 && daysUntil >= 0;

  return (
    <div className="bg-white rounded-lg shadow-md p-6 border-l-4 border-amber-500">
      <div className="flex items-start gap-4">
        <div className="bg-amber-100 p-3 rounded-lg">
          <Zap className="w-6 h-6 text-amber-600" />
        </div>
        <div className="flex-1">
          <h2 className="text-xl font-bold text-gray-900">Próxima Mantención</h2>
          <p className="text-gray-600 text-sm mt-1">{maintenance.serviceType}</p>

          <div className="grid grid-cols-1 md:grid-cols-3 gap-4 mt-4">
            <div>
              <p className="text-xs text-gray-600 uppercase font-medium">Fecha vencimiento</p>
              <div className="flex items-center gap-2 mt-1">
                <Calendar className="w-4 h-4 text-gray-400" />
                <p className="font-semibold text-gray-900">
                  {new Date(maintenance.dueDate).toLocaleDateString('es-CL')}
                </p>
              </div>
              {daysUntil >= 0 && (
                <p className={`text-xs mt-1 ${isSoon ? 'text-amber-600 font-medium' : 'text-gray-600'}`}>
                  En {daysUntil} días
                </p>
              )}
              {isOverdue && (
                <p className="text-xs text-red-600 font-medium mt-1">¡VENCIDA!</p>
              )}
            </div>

            <div>
              <p className="text-xs text-gray-600 uppercase font-medium">Km vencimiento</p>
              <p className="font-semibold text-gray-900 mt-1">
                {maintenance.dueKm?.toLocaleString()} km
              </p>
            </div>

            <div>
              <p className="text-xs text-gray-600 uppercase font-medium">Estado</p>
              <div className="mt-1">
                {isOverdue && (
                  <span className="inline-block bg-red-100 text-red-800 text-xs font-medium px-2.5 py-1 rounded">
                    Vencida
                  </span>
                )}
                {isSoon && (
                  <span className="inline-block bg-amber-100 text-amber-800 text-xs font-medium px-2.5 py-1 rounded">
                    Próxima
                  </span>
                )}
                {!isOverdue && !isSoon && (
                  <span className="inline-block bg-green-100 text-green-800 text-xs font-medium px-2.5 py-1 rounded">
                    Al día
                  </span>
                )}
              </div>
            </div>
          </div>

          {maintenance.description && (
            <div className="mt-4 p-3 bg-gray-50 rounded-lg">
              <p className="text-sm text-gray-700">{maintenance.description}</p>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
