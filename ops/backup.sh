#!/bin/sh
# Respaldo de PostgreSQL con rotación. Usa las variables PG* del entorno.
set -eu
STAMP=$(date +%Y%m%d_%H%M%S)
FILE="/backups/taller_${STAMP}.dump"
pg_dump --format=custom --file="$FILE"
find /backups -name 'taller_*.dump' -mtime +"${BACKUP_RETENTION_DAYS:-14}" -delete
echo "Respaldo creado: $FILE"
