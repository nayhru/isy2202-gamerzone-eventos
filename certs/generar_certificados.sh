#!/usr/bin/env bash
# Genera el certificado TLS autofirmado del sitio (keystore y truststore PKCS12) para frontend y backend.
# Las contraseñas se leen del archivo .env de la raíz del proyecto; nunca se escriben en el repositorio.
#
# Uso (Git Bash en Windows o Linux, con un JDK que incluya keytool):
#   cp .env.example .env      # y completar las contraseñas
#   bash certs/generar_certificados.sh
#
# Los .p12 y el .crt generados están en .gitignore: cada entorno genera los suyos.
set -euo pipefail

RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
CERTS="$RAIZ/certs"
ENV="$RAIZ/.env"

[ -f "$ENV" ] || { echo "Falta $ENV (copia .env.example a .env y completa las contraseñas)" >&2; exit 1; }
valor() { grep -E "^$1=" "$ENV" | head -1 | cut -d= -f2- | tr -d '\r'; }
CLAVE_KS="$(valor SSL_KEYSTORE_PASSWORD)"
CLAVE_TS="$(valor TRUSTSTORE_PASSWORD)"
for v in CLAVE_KS CLAVE_TS; do
  if [ -z "${!v}" ] || [[ "${!v}" == CAMBIAR* ]]; then
    echo "Define SSL_KEYSTORE_PASSWORD y TRUSTSTORE_PASSWORD en .env antes de generar" >&2; exit 1
  fi
done

KEYTOOL="keytool"
if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/keytool" -o -x "$JAVA_HOME/bin/keytool.exe" ]; then
  KEYTOOL="$JAVA_HOME/bin/keytool"
fi

for f in eventos-gamer.p12 truststore.p12 eventos-gamer.crt; do
  if [ -f "$CERTS/$f" ]; then
    echo "Ya existe certs/$f; muévelo a otra carpeta si quieres regenerarlo." >&2; exit 1
  fi
done

# Par de claves del sitio. El SAN cubre el acceso local y los nombres de los contenedores.
"$KEYTOOL" -genkeypair -alias eventos-gamer -keyalg RSA -keysize 2048 -validity 365 \
  -storetype PKCS12 -keystore "$CERTS/eventos-gamer.p12" -storepass "$CLAVE_KS" -keypass "$CLAVE_KS" \
  -dname "CN=localhost, OU=ISY2202, O=GamerZone Eventos, L=Santiago, C=CL" \
  -ext "SAN=dns:localhost,dns:backend,dns:frontend,ip:127.0.0.1"

# Certificado público, y truststore con el que el frontend valida a la API.
"$KEYTOOL" -exportcert -rfc -alias eventos-gamer -keystore "$CERTS/eventos-gamer.p12" \
  -storepass "$CLAVE_KS" -file "$CERTS/eventos-gamer.crt"
"$KEYTOOL" -importcert -noprompt -alias eventos-gamer -file "$CERTS/eventos-gamer.crt" \
  -storetype PKCS12 -keystore "$CERTS/truststore.p12" -storepass "$CLAVE_TS"

echo "Certificados generados en certs/ (eventos-gamer.p12, truststore.p12, eventos-gamer.crt)"
