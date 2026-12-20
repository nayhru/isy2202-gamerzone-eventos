#!/usr/bin/env bash
# Prueba de punta a punta contra los contenedores locales (frontend 8443, API 8444).
# Uso: con los contenedores arriba (docker compose up -d), ejecutar: bash e2e/pruebas_e2e.sh
# Valida el certificado TLS del proyecto (sin -k). Las credenciales de prueba se leen del README.
# Solo hace lecturas y escrituras que la aplicación debe rechazar: no deja datos nuevos en la BD.
RAIZ="$(cd "$(dirname "$0")/.." && pwd)"
F=https://localhost:8443; A=https://localhost:8444
CA_ORIG="$RAIZ/certs/eventos-gamer.crt"
TMP="$(mktemp -d)"; cp "$CA_ORIG" "$TMP/ca.crt"; CA="$TMP/ca.crt"
OK=0; FAIL=0
chk() { if [ "$2" = "$3" ]; then OK=$((OK+1)); printf "  OK   %s\n" "$1"; else FAIL=$((FAIL+1)); printf "  FALLA %s (esperado %s, obtenido %s)\n" "$1" "$3" "$2"; fi; }
cred() { grep -E "^\| $1 \|" "$RAIZ/README.md" | awk -F'|' '{gsub(/ /,"",$3); print $3}'; }
ADMIN=admin@eventosgamer.cl; U1=gamer1@eventosgamer.cl; U2=gamer2@eventosgamer.cl
PA=$(cred "$ADMIN"); PU=$(cred "$U1")
C="curl -s --max-time 20 --cacert $CA"

echo "== 1. Certificado TLS nuevo (validado con certs/eventos-gamer.crt, sin -k)"
chk "frontend 8443 presenta el certificado nuevo" "$($C -o /dev/null -w '%{http_code}' $F/home)" 200
chk "API 8444 presenta el certificado nuevo"      "$($C -o /dev/null -w '%{http_code}' $A/api/eventos/inicio)" 200

echo "== 2. Rutas públicas"
for r in / /home /eventos /login /registro; do chk "GET $r" "$($C -o /dev/null -w '%{http_code}' $F$r)" 200; done
chk "/recetas redirige al home" "$($C -o /dev/null -w '%{http_code} %{redirect_url}' $F/recetas)" "302 $F/home"
H=$($C -D - -o /dev/null $F/home)
for h in Content-Security-Policy Strict-Transport-Security X-Content-Type-Options Referrer-Policy; do
  chk "cabecera $h" "$(echo "$H" | grep -ic "^$h:")" 1; done

echo "== 3. Rutas privadas sin sesión"
for r in /eventos/1 /perfil /eventos/nuevo /admin/usuarios /admin/comentarios /empresa/marcas; do
  chk "$r pide login" "$($C -o /dev/null -w '%{redirect_url}' $F$r)" "$F/login"; done

login_front() { # $1 jar $2 user $3 pass -> imprime redirect
  local tok; tok=$($C -c "$1" -b "$1" $F/login | grep -o 'name="_csrf" value="[^"]*"' | head -1 | sed 's/.*value="//;s/"//')
  $C -c "$1" -b "$1" -o /dev/null -w '%{redirect_url}' --data-urlencode "username=$2" --data-urlencode "password=$3" --data-urlencode "_csrf=$tok" $F/login; }

echo "== 4. Login del frontend"
chk "contraseña incorrecta -> /login?error" "$(login_front $TMP/x.txt $U1 'incorrecta-123')" "$F/login?error"
chk "correo inexistente -> mismo /login?error" "$(login_front $TMP/y.txt noexiste@eventosgamer.cl 'incorrecta-123')" "$F/login?error"
chk "login USER (redirige a /eventos)" "$(login_front $TMP/u.txt $U1 "$PU")" "$F/eventos"
for r in /eventos/1 /perfil /eventos/nuevo; do chk "USER ve $r" "$($C -b $TMP/u.txt -o /dev/null -w '%{http_code}' $F$r)" 200; done
chk "USER en /admin/usuarios -> 403" "$($C -b $TMP/u.txt -o /dev/null -w '%{http_code}' $F/admin/usuarios)" 403
chk "USER en /admin/comentarios -> 403" "$($C -b $TMP/u.txt -o /dev/null -w '%{http_code}' $F/admin/comentarios)" 403
chk "login ADMIN (redirige a /eventos)" "$(login_front $TMP/a.txt $ADMIN "$PA")" "$F/eventos"
chk "ADMIN ve /admin/usuarios" "$($C -b $TMP/a.txt -o /dev/null -w '%{http_code}' $F/admin/usuarios)" 200
chk "ADMIN ve /admin/comentarios" "$($C -b $TMP/a.txt -o /dev/null -w '%{http_code}' $F/admin/comentarios)" 200
chk "la página de admin marca 'Tu cuenta'" "$($C -b $TMP/a.txt $F/admin/usuarios | grep -c 'Tu cuenta')" 1
chk "detalle muestra botón Reportar" "$([ $($C -b $TMP/u.txt $F/eventos/1 | grep -ci 'reportar') -ge 1 ] && echo si)" si
chk "PUT al frontend -> 405" "$($C -b $TMP/u.txt -X PUT -o /dev/null -w '%{http_code}' $F/home)" 405

echo "== 5. API REST"
X=e2e$RANDOM$RANDOM
api() { # $1 metodo $2 ruta $3 token $4 body -> imprime "codigo cuerpo"
  local auth=(); [ -n "$3" ] && auth=(-H "Authorization: Bearer $3")
  $C -X "$1" "${auth[@]}" -H "Content-Type: application/json" -H "X-XSRF-TOKEN: $X" -b "XSRF-TOKEN=$X" ${4:+-d "$4"} -w '\n%{http_code}' "$A$2"; }
code() { tail -1; }
tok() { api POST /api/auth/login "" "{\"email\":\"$1\",\"password\":\"$2\"}" | head -1 | sed 's/.*"token":"\([^"]*\)".*/\1/'; }
TA=$(tok $ADMIN "$PA"); TU=$(tok $U1 "$PU"); TU2=$(tok $U2 "$PU")
chk "login API admin entrega JWT" "$(echo "$TA" | grep -c '^ey')" 1
chk "POST sin token CSRF -> 403" "$($C -X POST -H 'Content-Type: application/json' -d '{}' -o /dev/null -w '%{http_code}' $A/api/auth/login)" 403
chk "login API contraseña mala -> 401" "$(api POST /api/auth/login "" "{\"email\":\"$U1\",\"password\":\"mala-123456\"}" | code)" 401
chk "detalle sin JWT -> 401" "$(api GET /api/eventos/1 | code)" 401
chk "detalle con JWT -> 200" "$(api GET /api/eventos/1 "$TU" | code)" 200
chk "JWT alterado -> 401" "$(api GET /api/eventos/1 "${TU}x" | code)" 401
chk "perfil con JWT -> 200 o 404" "$(api GET /api/perfil "$TU" | code | sed 's/404/200/')" 200
chk "USER en /api/admin/usuarios -> 403" "$(api GET /api/admin/usuarios "$TU" | code)" 403
chk "ADMIN en /api/admin/usuarios -> 200" "$(api GET /api/admin/usuarios "$TA" | code)" 200
chk "ADMIN en /api/admin/comentarios -> 200" "$(api GET /api/admin/comentarios "$TA" | code)" 200
chk "listado de usuarios no expone hashes" "$(api GET /api/admin/usuarios "$TA" | grep -ciE 'password|hash|\$2a\$')" 0
chk "DELETE -> 405 (nada se borra)" "$(api DELETE /api/eventos/1 "$TA" | code)" 405

echo "== 6. Moderación (rechazos: no se guarda nada)"
for t in "eres un imbecil" "p.u.t.4 madre" "te voy a matar" "vendo cuentas robadas" "PUUUUTA"; do
  chk "bloquea: $t" "$(api POST /api/eventos/1/comentarios "$TU" "{\"texto\":\"$t\"}" | code)" 400; done
chk "también bloquea al ADMIN" "$(api POST /api/eventos/1/comentarios "$TA" '{"texto":"te voy a matar"}' | code)" 400
chk "mensaje indica la categoría" "$(api POST /api/eventos/1/comentarios "$TU" '{"texto":"eres un imbecil"}' | grep -c 'normas de la comunidad (lenguaje ofensivo)')" 1
chk "compartir también se modera" "$(api POST /api/eventos/1/compartir "$TU" '{"destino":"SITIO","mensaje":"vendo cocaina"}' | code)" 400
chk "reportar comentario inexistente -> 404" "$(api POST /api/eventos/1/comentarios/999999/reporte "$TU2" | code)" 404
chk "ADMIN no puede desactivarse" "$(api PUT /api/admin/usuarios/$(api GET /api/admin/usuarios "$TA" | head -1 | grep -o '{[^}]*"admin@eventosgamer.cl"[^}]*}' | grep -o '"id":[0-9]*' | cut -d: -f2)/estado "$TA" '{"activo":false}' | code)" 400

echo "== 7. EFT: portal de empresas y ciclo de vida del JWT"
E1=empresa1@eventosgamer.cl; E2=empresa2@eventosgamer.cl; PE=$(cred "$E1")
TE1=$(tok $E1 "$PE"); TE2=$(tok $E2 "$PE")
chk "publicidad del inicio es pública" "$(api GET '/api/publicidad?seccion=INICIO' | code)" 200
chk "sección de publicidad inválida -> 400" "$(api GET '/api/publicidad?seccion=XYZ' | code)" 400
chk "EMPRESA ve sus marcas" "$(api GET /api/empresa/marcas "$TE1" | code)" 200
chk "USER en /api/empresa -> 403" "$(api GET /api/empresa/marcas "$TU" | code)" 403
chk "ADMIN en /api/empresa -> 403" "$(api GET /api/empresa/marcas "$TA" | code)" 403
M2=$(api GET /api/empresa/marcas "$TE2" | head -1 | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2)
chk "empresa no edita marca ajena (IDOR) -> 404" "$(api PUT /api/empresa/marcas/$M2 "$TE1" '{"nombre":"Ajena","mensaje":"Intento de modificar otra marca","tema":1,"secciones":[],"eventos":[],"activa":true}' | code)" 404
chk "marca con evento inexistente -> 400" "$(api POST /api/empresa/marcas "$TE1" '{"nombre":"Prueba","mensaje":"Mensaje publicitario de prueba","tema":1,"secciones":["INICIO"],"eventos":[999999],"activa":true}' | code)" 400
chk "marca con sitio http (no https) -> 400" "$(api POST /api/empresa/marcas "$TE1" '{"nombre":"Prueba","mensaje":"Mensaje publicitario de prueba","tema":1,"sitioWeb":"http://inseguro.cl","secciones":[],"eventos":[],"activa":true}' | code)" 400
chk "registro de empresa con datos inválidos -> 400" "$(api POST /api/auth/registro-empresa "" '{"nombre":"X","email":"no-valido","password":"corta"}' | code)" 400
RN=$(api POST /api/auth/renovar "$TU2" | head -1 | sed 's/.*"token":"\([^"]*\)".*/\1/')
chk "renovar entrega un JWT nuevo" "$(echo "$RN" | grep -c '^ey')" 1
chk "el JWT anterior queda revocado -> 401" "$(api GET /api/eventos/1 "$TU2" | code)" 401
chk "el JWT renovado funciona -> 200" "$(api GET /api/eventos/1 "$RN" | code)" 200
chk "logout revoca el JWT -> 204" "$(api POST /api/auth/logout "$RN" | code)" 204
chk "JWT tras logout -> 401" "$(api GET /api/eventos/1 "$RN" | code)" 401
chk "renovar sin JWT -> 401" "$(api POST /api/auth/renovar | code)" 401
chk "login EMPRESA en el frontend" "$(login_front $TMP/e.txt $E1 "$PE")" "$F/eventos"
chk "EMPRESA ve /empresa/marcas" "$($C -b $TMP/e.txt -o /dev/null -w '%{http_code}' $F/empresa/marcas)" 200
chk "USER en /empresa/marcas -> 403" "$($C -b $TMP/u.txt -o /dev/null -w '%{http_code}' $F/empresa/marcas)" 403
chk "/registro/empresa es pública" "$($C -o /dev/null -w '%{http_code}' $F/registro/empresa)" 200
chk "el inicio muestra publicidad desde la BD" "$([ $($C $F/home | grep -c 'pub-marca') -ge 1 ] && echo si)" si

echo
echo "Resultado: $OK correctas, $FAIL fallidas"
