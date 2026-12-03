#!/bin/bash
# Busca un eventId en operacion.jsonl y en el RDS del servicio (se corre en la EC2 del servicio)
# Uso: ./scripts/buscar-evento.sh <eventId>
ID=${1:?falta el eventId}
LOG=${LOG_OPERACION:-$HOME/logs/operacion.jsonl}

# Datos de conexion desde ~/ms.env
URL=$(grep '^DB_URL=' ~/ms.env | cut -d= -f2-)
HOST=$(echo "$URL" | sed 's#.*//\([^:/]*\).*#\1#')
BASE=$(echo "$URL" | sed 's#.*/##; s#?.*##')
USUARIO=$(grep '^DB_USER=' ~/ms.env | cut -d= -f2-)
CLAVE=$(grep '^DB_PASSWORD=' ~/ms.env | cut -d= -f2-)

echo "== Log =="
grep "$ID" "$LOG" || echo "(sin registros en el log)"

echo "== RDS =="
for TABLA in seguimiento_solicitud seguimiento_estado revision_prioridad; do
  docker run --rm -e PGPASSWORD="$CLAVE" postgres:16-alpine psql -h "$HOST" -U "$USUARIO" -d "$BASE" -At \
    -c "select '$TABLA', row_to_json(t) from $TABLA t where event_id = '$ID'" 2>/dev/null
done
