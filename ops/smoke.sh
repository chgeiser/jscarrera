#!/bin/sh
# Verificación posterior al despliegue. Uso: sh ops/smoke.sh https://taller.ejemplo.cl
# Falla (exit 1) si algún control de producción no se cumple.
set -u
BASE="${1:?Uso: smoke.sh https://dominio}"
fail=0

check() {
  if [ "$2" = "ok" ]; then echo "OK    $1"; else echo "FALLA $1"; fail=1; fi
}

headers=$(curl -sSI "$BASE/") || { echo "No se pudo conectar a $BASE"; exit 1; }
status() { curl -s -o /dev/null -w '%{http_code}' "$@"; }

check "HTTP redirige a HTTPS" "$([ "$(status "http://${BASE#https://}/")" = "301" ] && echo ok)"
check "HSTS presente" "$(echo "$headers" | grep -qi '^strict-transport-security' && echo ok)"
check "CSP presente" "$(echo "$headers" | grep -qi '^content-security-policy' && echo ok)"
check "X-Frame-Options presente" "$(echo "$headers" | grep -qi '^x-frame-options' && echo ok)"
check "Versión de nginx oculta" "$(echo "$headers" | grep -qiE '^server: nginx/' || echo ok)"
check "Health del backend" "$([ "$(status "$BASE/api/actuator/health")" = "200" ] && echo ok)"
check "Actuator no expone otros endpoints" "$([ "$(status "$BASE/api/actuator/env")" != "200" ] && echo ok)"
check "Swagger deshabilitado" "$([ "$(status "$BASE/swagger-ui/index.html")" != "200" ] && echo ok)"
check "API exige autenticación" "$([ "$(status "$BASE/api/v1/dashboard")" = "401" ] && echo ok)"
check "Portal QR responde 404 uniforme" "$([ "$(status "$BASE/public/v1/vehicle/no-existe")" = "404" ] && echo ok)"
check "Login con clave inválida da 401" "$([ "$(status -X POST -H 'Content-Type: application/json' -d '{"username":"x","password":"x"}' "$BASE/api/auth/login")" = "401" ] && echo ok)"

exit $fail
