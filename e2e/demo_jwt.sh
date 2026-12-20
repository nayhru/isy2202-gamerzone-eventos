#!/usr/bin/env bash
# EFT: demostración del ciclo de vida del JWT contra la API desplegada (https://localhost:8444).
# Generación, validación de la firma, renovación, revocación del token anterior y cierre de sesión.
# Uso: con los contenedores arriba, ejecutar: bash e2e/demo_jwt.sh
RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
A=https://localhost:8444
TMP="$(mktemp -d)"; cp "$RAIZ/certs/eventos-gamer.crt" "$TMP/ca.crt"
C="curl -s --max-time 20 --cacert $TMP/ca.crt -H X-XSRF-TOKEN:demo -b XSRF-TOKEN=demo -H Content-Type:application/json"
cred() { grep -E "^\| $1 \|" "$RAIZ/README.md" | awk -F'|' '{gsub(/ /,"",$3); print $3}'; }
U=gamer1@eventosgamer.cl
payload() { local p; p=$(echo "$1" | cut -d. -f2 | tr '_-' '/+'); while [ $(( ${#p} % 4 )) -ne 0 ]; do p="$p="; done; echo "$p" | base64 -d 2>/dev/null; }
corto() { echo "${1:0:28}...${1: -12}"; }
estado() { $C -o /dev/null -w '%{http_code}' -H "Authorization: Bearer $1" "$A$2"; }

echo "== 1. Inicio de sesión de $U: la API genera un JWT firmado (HS256)"
T1=$($C -X POST $A/api/auth/login -d "{\"email\":\"$U\",\"password\":\"$(cred $U)\"}" | sed 's/.*"token":"\([^"]*\)".*/\1/')
echo "   token:     $(corto "$T1")"
echo "   contenido: $(payload "$T1")"
echo
echo "== 2. Validación: el token firmado abre una ruta privada"
echo "   GET /api/perfil con el token ............................. $(estado "$T1" /api/perfil)"
# Se cambia un carácter del medio de la firma (el último puede contener solo bits de relleno).
I=$(( ${#T1} - 10 )); C10="${T1:$I:1}"; FALSO="${T1:0:$I}$( [ "$C10" = A ] && echo B || echo A )${T1:$((I+1))}"
echo "   GET /api/perfil con la firma alterada (un carácter) ....... $(estado "$FALSO" /api/perfil)"
echo "   GET /api/perfil sin token ................................. $($C -o /dev/null -w '%{http_code}' $A/api/perfil)"
echo
echo "== 3. Renovación: POST /api/auth/renovar entrega un token nuevo"
T2=$($C -X POST -H "Authorization: Bearer $T1" $A/api/auth/renovar | sed 's/.*"token":"\([^"]*\)".*/\1/')
echo "   token nuevo: $(corto "$T2")"
echo "   contenido:   $(payload "$T2")"
echo "   (jti distinto, mismo \"inicio\": la sesión no puede alargarse más de 8 horas)"
echo
echo "== 4. Anti robo de token: el token anterior quedó revocado"
echo "   GET /api/perfil con el token anterior ..................... $(estado "$T1" /api/perfil)"
echo "   GET /api/perfil con el token nuevo ........................ $(estado "$T2" /api/perfil)"
echo
echo "== 5. Cierre de sesión: POST /api/auth/logout revoca el token"
echo "   POST /api/auth/logout ..................................... $($C -o /dev/null -w '%{http_code}' -X POST -H "Authorization: Bearer $T2" $A/api/auth/logout)"
echo "   GET /api/perfil con el mismo token ........................ $(estado "$T2" /api/perfil)"
echo "   POST /api/auth/renovar con el mismo token ................. $($C -o /dev/null -w '%{http_code}' -X POST -H "Authorization: Bearer $T2" $A/api/auth/renovar)"
rm -rf "$TMP"
