import { FileText, Image } from 'lucide-react';
import { type PublicAttachmentDto } from '../../types/public';

interface PublicAttachmentsProps {
  attachments: PublicAttachmentDto[];
}

const stageLabels: Record<string, string> = {
  'ANTES': 'Antes de la reparación',
  'DURANTE': 'Durante la reparación',
  'DESPUES': 'Después de la reparación',
};

const isImageFile = (mimeType: string) => mimeType.startsWith('image/');
const isPdfFile = (mimeType: string) => mimeType === 'application/pdf';

export default function PublicAttachments({ attachments }: PublicAttachmentsProps) {
  const images = attachments.filter(a => isImageFile(a.mimeType));
  const documents = attachments.filter(a => isPdfFile(a.mimeType));

  return (
    <div className="bg-white rounded-lg shadow-md p-6">
      <h2 className="text-xl font-bold text-gray-900 mb-6">Documentos y Fotos</h2>

      <div className="space-y-8">
        {/* Fotos */}
        {images.length > 0 && (
          <div>
            <h3 className="text-lg font-semibold text-gray-900 mb-4 flex items-center gap-2">
              <Image className="w-5 h-5" />
              Fotos de diagnóstico
            </h3>
            <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
              {images.map((attachment, idx) => (
                <div key={idx} className="group relative overflow-hidden rounded-lg bg-gray-100">
                  <img
                    src={attachment.url}
                    alt={attachment.filename}
                    className="w-full h-48 object-cover group-hover:scale-105 transition-transform"
                  />
                  <div className="absolute inset-0 bg-black/0 group-hover:bg-black/20 transition-colors flex items-end">
                    <div className="w-full p-3 bg-gradient-to-t from-black/70 to-transparent text-white">
                      <p className="text-xs truncate font-medium">
                        {attachment.filename}
                      </p>
                      <p className="text-xs text-gray-300">
                        {stageLabels[attachment.stage as keyof typeof stageLabels] || attachment.stage}
                      </p>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}

        {/* Documentos */}
        {documents.length > 0 && (
          <div>
            <h3 className="text-lg font-semibold text-gray-900 mb-4 flex items-center gap-2">
              <FileText className="w-5 h-5" />
              Reportes y Documentos
            </h3>
            <div className="space-y-2">
              {documents.map((attachment, idx) => (
                <a
                  key={idx}
                  href={attachment.url}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="flex items-center gap-3 p-3 border border-gray-200 rounded-lg hover:bg-gray-50 transition-colors group"
                >
                  <div className="bg-red-100 p-2 rounded group-hover:bg-red-200 transition-colors">
                    <FileText className="w-5 h-5 text-red-600" />
                  </div>
                  <div className="flex-1">
                    <p className="font-medium text-gray-900 truncate">
                      {attachment.filename}
                    </p>
                    <p className="text-xs text-gray-500">
                      {stageLabels[attachment.stage as keyof typeof stageLabels] || attachment.stage}
                    </p>
                  </div>
                  <span className="text-xs font-medium text-blue-600 group-hover:underline">
                    Descargar
                  </span>
                </a>
              ))}
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
