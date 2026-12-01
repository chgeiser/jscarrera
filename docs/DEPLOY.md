# Despliegue en VPS Linux (HTTPS) y respaldos

> Endurecimiento del VPS y checklist de producción: [PHASE8.md](PHASE8.md).

## Requisitos
Docker + Docker Compose v2.24 o superior, un dominio apuntando al VPS (registro A) y puertos 80/443 abiertos.

## Desarrollo local
```bash
cp .env.example .env        # completar POSTGRES_PASSWORD
docker compose up -d --build
# Sitio: http://localhost   ·   API health: http://localhost/api/actuator/health
```
Sin Docker: `cd backend && mvn spring-boot:run` (PostgreSQL local en 5432) y `cd frontend && npm install && npm run dev`.

## Producción con HTTPS
1. `cp .env.example .env` y definir `POSTGRES_PASSWORD` (aleatoria), `DOMAIN`, `CORS_ALLOWED_ORIGINS=https://<dominio>`, `JWT_SECRET` (`openssl rand -base64 48`; sin él el backend no arranca) y `BOOTSTRAP_ADMIN_PASSWORD` (12+ caracteres) para crear el primer administrador. Tras el primer arranque, borrar `BOOTSTRAP_ADMIN_PASSWORD` del `.env` y reiniciar el backend.
2. Emitir el certificado (puerto 80 libre, aún sin levantar el frontend):
   ```bash
   docker compose -f docker-compose.yml -f docker-compose.prod.yml --profile certbot run --rm -p 80:80 certbot \
     certonly --standalone -d <dominio> --agree-tos -m <correo> --no-eff-email
   ```
3. Levantar: `docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d --build`
4. Renovación (cron mensual en el VPS):
   ```bash
   C="docker compose -f docker-compose.yml -f docker-compose.prod.yml"
   $C stop frontend && $C --profile certbot run --rm -p 80:80 certbot renew && $C start frontend
   ```

## Logs y monitoreo
`docker compose logs -f backend` · estado/salud: `docker compose ps` (healthchecks en los 3 servicios) · `GET /api/actuator/health`.

## Respaldo y restauración de PostgreSQL
Respaldo automático diario con retención: `docker compose --profile backup up -d` (archivos `taller_*.dump` en el volumen `backups`).

Respaldo manual:
```bash
docker compose exec -T database sh -c 'pg_dump -U "$POSTGRES_USER" -Fc "$POSTGRES_DB"' > taller.dump
```
Restauración (detiene el backend para evitar escrituras):
```bash
docker compose stop backend
docker compose exec -T database sh -c 'pg_restore -U "$POSTGRES_USER" -d "$POSTGRES_DB" --clean --if-exists --no-owner' < taller.dump
docker compose start backend
```
Copiar también el volumen `uploads` (adjuntos) y guardar los respaldos fuera del VPS.
