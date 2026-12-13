#!/bin/bash
# Usuario de la aplicación con privilegios mínimos (solo datos, sin DDL ni acceso a otras bases).
# La contraseña llega por la variable de entorno APP_DB_PASSWORD; no queda escrita en ningún archivo.
set -e
mysql --protocol=socket -uroot -p"${MYSQL_ROOT_PASSWORD}" <<-EOSQL
    CREATE USER IF NOT EXISTS 'app_eventos'@'%' IDENTIFIED BY '${APP_DB_PASSWORD}';
    GRANT SELECT, INSERT, UPDATE, DELETE ON eventos_gamer.* TO 'app_eventos'@'%';
    FLUSH PRIVILEGES;
EOSQL
