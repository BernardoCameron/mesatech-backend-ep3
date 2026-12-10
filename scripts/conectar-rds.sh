#!/bin/bash
# Entra a la RDS del servicio de esta EC2 (lee ~/ms.env, no muestra la clave)
# Uso: ./scripts/conectar-rds.sh            abre psql
#      ./scripts/conectar-rds.sh "select ..."   corre una consulta y sale

URL=$(grep '^DB_URL=' ~/ms.env | cut -d= -f2-)
HOST=$(echo "$URL" | sed 's#.*//\([^:/]*\).*#\1#')
BASE=$(echo "$URL" | sed 's#.*/##; s#?.*##')
USUARIO=$(grep '^DB_USER=' ~/ms.env | cut -d= -f2-)
export PGPASSWORD=$(grep '^DB_PASSWORD=' ~/ms.env | cut -d= -f2-)

echo "Conectando a $BASE en $HOST"

if [ -n "$1" ]; then
  docker run --rm -e PGPASSWORD postgres:16-alpine psql -h "$HOST" -U "$USUARIO" -d "$BASE" -c "$1"
else
  docker run --rm -it -e PGPASSWORD postgres:16-alpine psql -h "$HOST" -U "$USUARIO" -d "$BASE"
fi
