#!/bin/bash
# Reinicia ms-solicitudes en la EC2 con otra concurrencia y demora (para la prueba de lag)
# Uso: ./scripts/reiniciar-solicitudes.sh <concurrencia> <demora_ms>   Ej: ./scripts/reiniciar-solicitudes.sh 1 500
# Requiere la imagen ms-solicitudes ya construida y ~/ms.env con las variables de conexion
CONCURRENCIA=${1:-3}
DEMORA=${2:-0}
docker rm -f ms-solicitudes 2>/dev/null
docker run -d --name ms-solicitudes --restart unless-stopped --env-file ~/ms.env \
  -e KAFKA_CONCURRENCIA="$CONCURRENCIA" -e DEMORA_ESTADO_MS="$DEMORA" \
  -v ~/logs:/logs -p 8081:8081 ms-solicitudes
echo "ms-solicitudes reiniciado: concurrencia=$CONCURRENCIA demora_ms=$DEMORA"
