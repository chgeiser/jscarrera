# Fase 8 – Pruebas integrales, seguridad, optimización, HTTPS y guía VPS

Despliegue paso a paso: [DEPLOY.md](DEPLOY.md). Esta fase agrega el endurecimiento y el **checklist de producción** (al final).

## Cambios de seguridad

| Hallazgo | Corrección |
|---|---|
| `JWT_SECRET` tenía un valor por defecto público y compose no lo pasaba al backend: producción habría firmado con un secreto conocido | El perfil `prod` exige `JWT_SECRET` (sin default), compose lo exige (`:?`) y el backend valida al arrancar que sea Base64 de 256+ bits. `.env.example` ya no trae un secreto real |
| Login y portal QR sin límite de intentos (el comentario lo decía, el código no) | `RateLimitFilter`: login 10/min y portal `/public/v1/**` 60/min por IP (`RATE_LIMIT_LOGIN_PER_MINUTE`, `RATE_LIMIT_PUBLIC_PER_MINUTE`), responde 429 + `Retry-After`. En memoria: válido para 1 instancia |
| Un refresh token servía como access token y un access token como refresh | El filtro solo acepta tokens `ACCESS`; `/auth/refresh` solo `REFRESH` |
| Credenciales inválidas devolvían 500 y "usuario inactivo" distinguía cuentas | Ahora 401 `Credenciales inválidas`, mismo mensaje para usuario inexistente, inactivo o clave errónea |
| Cookie `refreshToken=token` falsa en el login | Eliminada |
| No existía forma de crear el primer usuario en una base nueva | `AdminBootstrap`: crea el admin si no hay usuarios y `BOOTSTRAP_ADMIN_PASSWORD` está definida (mín. 12 caracteres) |
| Los adjuntos se guardaban en `/app/uploads` (se pierden al reconstruir), no en el volumen `uploads` | `APP_STORAGE_PATH=/data/uploads` en compose |
| `JAVA_OPTS` del Dockerfile no se aplicaba (ENTRYPOINT en forma exec) | `sh -c "exec java $JAVA_OPTS …"` |
| Sesión vencida (token de 15 min) dejaba la UI con errores 401 | Interceptor: 401 con sesión → limpia y vuelve a `/login` |
| Cabeceras | Nginx: CSP, Permissions-Policy, `server_tokens off`; HSTS ya existía en el sitio HTTPS |

Ya correctos y verificados en revisión: CORS por lista explícita, contraseñas BCrypt(12), adjuntos con lista blanca de tipos + verificación de firma + nombre aleatorio + anti path traversal, Swagger deshabilitado en `prod`, actuator solo `health`, PostgreSQL en red interna sin puertos publicados, contenedor backend sin root.

## Optimización

- `V2__reporting_indexes.sql`: índices sobre `work_orders(delivered_at)` (parcial, solo ENTREGADAS) y `entry_at`, usados por dashboard, rentabilidad y reportes.
- Pool Hikari acotado (`DB_POOL_SIZE`, 10 por defecto), batch de Hibernate, compresión JSON, apagado ordenado, `-XX:+ExitOnOutOfMemoryError` para que Docker reinicie el backend.
- Nginx: `gzip_vary`, `gzip_min_length`, cache de sesión TLS; `/assets/` con cache inmutable de 1 año.

## Pruebas

- `SecurityChainTest` (9 casos, sin base de datos): 401 sin token / token falso / refresh como access, 403 sin permiso, KPI financieros ocultos sin `FINANCE_READ`, reportes financieros restringidos, formato inválido → 400, login 401 uniforme, 429 en login y portal QR por IP.
- `RateLimiterTest`, `AdminBootstrapTest`; `AuthControllerTest` actualizado a 401.
- `.github/workflows/ci.yml`: en cada push/PR corre `mvn verify` con PostgreSQL (incluye `AuthControllerTest` y `ApplicationIntegrationTest`, que validan Flyway y las entidades contra una base real) y `tsc` + `vitest` + `build` del frontend.
- `ops/smoke.sh https://<dominio>`: verificación posterior al despliegue (redirección HTTPS, HSTS, CSP, health, Swagger y actuator cerrados, 401/404 esperados).

## Guía de endurecimiento del VPS (Ubuntu/Debian)

```bash
# 1. Usuario sin root + SSH solo con llave
adduser deploy && usermod -aG sudo,docker deploy
# /etc/ssh/sshd_config: PermitRootLogin no · PasswordAuthentication no  → systemctl restart ssh

# 2. Firewall: solo SSH, HTTP y HTTPS
ufw default deny incoming && ufw allow OpenSSH && ufw allow 80,443/tcp && ufw enable
# Docker publica puertos saltándose ufw: por eso compose solo publica 80/443 (la BD no publica nada).

# 3. Parches automáticos y protección contra fuerza bruta de SSH
apt install -y unattended-upgrades fail2ban

# 4. Respaldos
docker compose --profile backup up -d          # diario, retención BACKUP_RETENTION_DAYS
# copiar el volumen backups y uploads fuera del VPS (rsync/rclone) y PROBAR una restauración (ver DEPLOY.md)

# 5. Renovación del certificado: cron mensual de DEPLOY.md  ·  Verificación:
sh ops/smoke.sh https://<dominio>
```

## Checklist de producción

**Antes de publicar**
- [ ] DNS (registro A) apunta al VPS; puertos 80/443 abiertos, el resto cerrado (`ufw status`).
- [ ] `.env` con `POSTGRES_PASSWORD`, `JWT_SECRET` (`openssl rand -base64 48`), `DOMAIN`, `CORS_ALLOWED_ORIGINS=https://<dominio>`; `.env` fuera del repositorio.
- [ ] `BOOTSTRAP_ADMIN_PASSWORD` definida solo para el primer arranque; luego eliminada del `.env`.
- [ ] Certificado Let's Encrypt emitido y cron de renovación instalado.
- [ ] `docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d --build` y los 3 servicios en `healthy`.

**Después de publicar**
- [ ] `sh ops/smoke.sh https://<dominio>` sin FALLA.
- [ ] Iniciar sesión con el admin, cambiar/rotar su clave y crear los usuarios reales; eliminar `BOOTSTRAP_ADMIN_PASSWORD` y `docker compose up -d backend`.
- [ ] Crear una orden de prueba, adjuntar una foto y descargar el PDF; verificar que la foto sobrevive a `docker compose up -d --build`.
- [ ] Verificar el QR público desde un teléfono (sin datos personales ni precios).
- [ ] Respaldo diario activo, una copia fuera del VPS y **una restauración probada** en otra máquina.
- [ ] Revisar `docker compose logs backend` sin errores y `unattended-upgrades` activo.

## Pendiente / no verificado

- No hay PostgreSQL ni Docker en este entorno: la migración V2, el SQL de las fases 6–7 y el flujo completo contra una base real **solo se validarán en CI** (workflow nuevo) o en el primer despliegue.
- La CSP no se probó en un navegador. Si algo del frontend se bloquea, la consola indica la directiva; ajustar en `frontend/nginx*.conf*`.
- El token de acceso dura 15 min y el endpoint `/auth/refresh` no es usable por la SPA (el login no entrega el refresh token y el logout no lo revoca): hoy, al vencer, el usuario vuelve a iniciar sesión. Decidir si se implementa refresh con cookie HttpOnly o se amplía la duración.
- Rate limit en memoria: si se escala a varias instancias, pasar a Redis (como indica DISENO.md).
- Sin 2FA ni bloqueo de cuenta por intentos fallidos (el límite por IP mitiga la fuerza bruta).

> **Solo desarrollo:** `BOOTSTRAP_ALLOW_WEAK_PASSWORD=true` permite un admin con clave corta (p. ej. `admin`). Nunca activarlo en producci�n.
