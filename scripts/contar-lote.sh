#!/bin/bash
# Cuenta en el RDS de solicitudes las filas de un lote de la prueba de lag (eventId b<corrida>...)
# Uso: ./scripts/contar-lote.sh <corrida>      Ej: ./scripts/contar-lote.sh 3
CORRIDA=${1:?falta la corrida}
PREFIJO=$(printf 'b%07d' "$CORRIDA")

URL=$(grep '^DB_URL=' ~/ms.env | cut -d= -f2-)
HOST=$(echo "$URL" | sed 's#.*//\([^:/]*\).*#\1#')
BASE=$(echo "$URL" | sed 's#.*/##; s#?.*##')
USUARIO=$(grep '^DB_USER=' ~/ms.env | cut -d= -f2-)
CLAVE=$(grep '^DB_PASSWORD=' ~/ms.env | cut -d= -f2-)

docker run --rm -e PGPASSWORD="$CLAVE" postgres:16-alpine psql -h "$HOST" -U "$USUARIO" -d "$BASE" \
  -c "select situacion, count(*) as filas from seguimiento_estado where event_id::text like '$PREFIJO%' group by situacion"
