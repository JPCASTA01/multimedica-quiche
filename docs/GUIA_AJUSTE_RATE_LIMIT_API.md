# GUIA_AJUSTE_RATE_LIMIT_API

Objetivo: ajustar umbrales de `API_RATE_LIMIT` con criterio operativo, sin tocar codigo.

## Alcance
- Sistema: `Multimedica Quiche` (una ubicacion).
- Fuentes de observacion:
  - `General > Actividad` (bloqueos 24h, top endpoints, top IPs).
  - Bitacora de eventos `API_RATE_LIMIT`.

## Variables de configuracion (produccion)
- `SECURITY_API_RATE_LIMIT_WINDOW_SECONDS` (ventana en segundos).
- `SECURITY_API_RATE_LIMIT_DEFAULT_REQUESTS` (umbral default por ruta no especializada).
- `SECURITY_API_RATE_LIMIT_PACIENTES_REQUESTS`
- `SECURITY_API_RATE_LIMIT_DOCTORES_REQUESTS`
- `SECURITY_API_RATE_LIMIT_HONORARIOS_REQUESTS`
- `SECURITY_API_RATE_LIMIT_FARMACIA_EXTERNA_REQUESTS`
- `SECURITY_API_RATE_LIMIT_ALERT_HIGH_24H` (alerta amarilla en tablero).
- `SECURITY_API_RATE_LIMIT_ALERT_CRITICAL_24H` (alerta roja en tablero).
- `SECURITY_API_RATE_LIMIT_AUDIT_WINDOW_MINUTES` (throttling de logs por IP+endpoint).

## Valores iniciales recomendados

### Horario laboral (06:00-20:00)
- `WINDOW_SECONDS=60`
- `DEFAULT_REQUESTS=120`
- `PACIENTES_REQUESTS=90`
- `DOCTORES_REQUESTS=120`
- `HONORARIOS_REQUESTS=80`
- `FARMACIA_EXTERNA_REQUESTS=120`
- `ALERT_HIGH_24H=50`
- `ALERT_CRITICAL_24H=120`

### Horario no laboral (20:00-06:00)
- Mantener misma ventana (`60` seg) y bajar umbrales 20%-30%:
- `DEFAULT_REQUESTS=90`
- `PACIENTES_REQUESTS=70`
- `DOCTORES_REQUESTS=90`
- `HONORARIOS_REQUESTS=60`
- `FARMACIA_EXTERNA_REQUESTS=90`
- `ALERT_HIGH_24H=30`
- `ALERT_CRITICAL_24H=80`

Nota:
- Si no se automatiza cambio por horario, usar perfil conservador unico (intermedio):
  - `DEFAULT=100`, `PACIENTES=80`, `DOCTORES=100`, `HONORARIOS=70`, `FARMACIA_EXTERNA=100`, `HIGH_24H=40`, `CRITICAL_24H=100`.

## Proceso de recalibracion (cada 7 dias)
1. Revisar `General > Actividad` (ultimas 24h) en 3 cortes:
   - 10:00 (carga laboral)
   - 16:00 (pico tarde)
   - 22:00 (no laboral)
2. Registrar:
   - total de `API_RATE_LIMIT` 24h
   - top 3 endpoints
   - top 3 IPs
3. Decidir ajuste por endpoint:
   - Si hay bloqueos legitimos repetidos: subir umbral 10%-15%.
   - Si hay abuso claro (misma IP/endpoint): bajar umbral 10%-20%.
4. Nunca cambiar mas de 20% por iteracion.
5. Aplicar cambios y monitorear 48 horas.
6. Registrar decision en bitacora (`BITACORA_ACTUAL` + linea en `BITACORA_OPERATIVA`).

## Reglas de seguridad para cambios
- No ajustar mas de 2 endpoints en la misma ventana de cambio.
- Mantener `CRITICAL_24H >= HIGH_24H * 2` como referencia inicial.
- Si el tablero entra en rojo por 2 dias seguidos:
  - reducir umbrales del endpoint afectado,
  - revisar IPs en top y aplicar contencion perimetral (WAF/proxy) si aplica.

## Checklist rapido antes de cerrar ajuste
- [ ] Variables aplicadas en entorno correcto.
- [ ] Compilacion/verificacion minima completada.
- [ ] Tablero visible sin errores.
- [ ] Bitacora actualizada.
