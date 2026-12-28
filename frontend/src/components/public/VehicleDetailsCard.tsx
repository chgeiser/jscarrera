import { Car } from 'lucide-react';
import { type PublicVehicleDto } from '../../types/public';

interface VehicleDetailsCardProps {
  vehicle: PublicVehicleDto;
}

export default function VehicleDetailsCard({ vehicle }: VehicleDetailsCardProps) {
  return (
    <div className="bg-white border border-gray-200 rounded-lg p-6">
      <div className="flex items-start gap-4">
        <div className="bg-blue-100 p-3 rounded-lg">
          <Car className="w-8 h-8 text-blue-600" />
        </div>
        <div className="flex-1 min-w-0">
          <h2 className="text-2xl font-bold text-gray-900">
            {vehicle.brand} {vehicle.model}
          </h2>
          <div className="grid grid-cols-2 md:grid-cols-4 gap-4 mt-4">
            <div>
              <p className="text-sm text-gray-600">Patente</p>
              <p className="text-lg font-semibold text-gray-900">{vehicle.plate}</p>
            </div>
            <div>
              <p className="text-sm text-gray-600">Año</p>
              <p className="text-lg font-semibold text-gray-900">{vehicle.year}</p>
            </div>
            <div>
              <p className="text-sm text-gray-600">Combustible</p>
              <p className="text-lg font-semibold text-gray-900">{vehicle.fuelType}</p>
            </div>
            <div>
              <p className="text-sm text-gray-600">Km actuales</p>
              <p className="text-lg font-semibold text-gray-900">{vehicle.currentKm.toLocaleString()}</p>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
