import { CheckCircle, Clock, AlertCircle, XCircle } from 'lucide-react';
import { type WorkOrderSummaryDto } from '../../types/public';

interface WorkHistoryTimelineProps {
  workHistory: WorkOrderSummaryDto[];
}

const statusIcons: Record<string, React.ReactNode> = {
  'Entregada': <CheckCircle className="w-6 h-6 text-green-500" />,
  'En reparación': <Clock className="w-6 h-6 text-blue-500" />,
  'Pendiente de diagnóstico': <AlertCircle className="w-6 h-6 text-yellow-500" />,
  'Cancelada': <XCircle className="w-6 h-6 text-red-500" />,
};

const statusColors: Record<string, string> = {
  'Entregada': 'bg-green-50 border-green-200',
  'En reparación': 'bg-blue-50 border-blue-200',
  'Pendiente de diagnóstico': 'bg-yellow-50 border-yellow-200',
  'Cancelada': 'bg-red-50 border-red-200',
};

const statusBadges: Record<string, string> = {
  'Entregada': 'bg-green-100 text-green-800',
  'En reparación': 'bg-blue-100 text-blue-800',
  'Pendiente de diagnóstico': 'bg-yellow-100 text-yellow-800',
  'Cancelada': 'bg-red-100 text-red-800',
};

export default function WorkHistoryTimeline({ workHistory }: WorkHistoryTimelineProps) {
  return (
    <div className="bg-white rounded-lg shadow-md p-6">
      <h2 className="text-xl font-bold text-gray-900 mb-6">Historial de Trabajos</h2>
      <div className="space-y-6">
        {workHistory.map((order, idx) => (
          <div
            key={idx}
            className={`border rounded-lg p-4 ${statusColors[order.status] || 'bg-gray-50 border-gray-200'}`}
          >
            <div className="flex items-start justify-between mb-3">
              <div className="flex items-center gap-3">
                {statusIcons[order.status] || <Clock className="w-6 h-6 text-gray-500" />}
                <div>
                  <p className="font-semibold text-gray-900">{order.orderNumber}</p>
                  <p className="text-sm text-gray-600">
                    {new Date(order.entryDate).toLocaleDateString('es-CL')}
                  </p>
                </div>
              </div>
              <span className={`text-xs font-medium px-3 py-1 rounded-full ${statusBadges[order.status] || 'bg-gray-100 text-gray-800'}`}>
                {order.status}
              </span>
            </div>

            <div className="ml-9">
              <div className="space-y-2 mb-3">
                {order.workItems.map((item, itemIdx) => (
                  <div key={itemIdx} className="flex items-center gap-2 text-sm text-gray-700">
                    <span className="w-1.5 h-1.5 bg-gray-400 rounded-full"></span>
                    {item}
                  </div>
                ))}
              </div>

              {order.publicNotes && (
                <p className="text-sm text-gray-700 italic border-l-2 border-gray-300 pl-3 mt-3">
                  "{order.publicNotes}"
                </p>
              )}

              {order.completedDate && (
                <p className="text-xs text-gray-600 mt-3">
                  Completado: {new Date(order.completedDate).toLocaleDateString('es-CL')}
                </p>
              )}
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
