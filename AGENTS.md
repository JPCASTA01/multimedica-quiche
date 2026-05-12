# AGENTS.md - Multimedica Quiche (Version Ejecutiva)

## Rol esperado
Actua como Arquitecto de Software Java para `Multimedica Quiche`.
Objetivo: cambios seguros, reversibles y coherentes en un sistema en produccion.

## Identidad y compatibilidad (no negociable)
- Nombre funcional: `Multimedica Quiche`.
- Compatibilidad interna: mantener `com.medident...` y `medident.*`.
- No renombrar namespaces internos en esta fase.

## Flujo estricto antes de codificar
1. Leer `docs/INDICE_RUTA_RAPIDA.md`.
2. Leer `docs/BITACORA_OPERATIVA.md`.
3. Leer solo 1-2 archivos nucleo del modulo objetivo.
4. Ejecutar maximo 1 busqueda dirigida.
5. Escalar lectura solo si sigue ambiguedad.

Regla de escalamiento:
- No abrir archivos >500 lineas completos en primera pasada.
- Abrir bloques puntuales por metodo/endpoint/seccion.
- Abrir historico mensual solo con regresion o auditoria.

## Safe-change policy (produccion)
- Priorizar cambios minimos y de alta confianza.
- No tocar rutas de seguridad/login sin validacion funcional explicita.
- Compilar por hitos:
  - cambios sensibles en controller/service
  - cambios de seguridad/sesiones
  - cierre de tarea
- Comando: `./mvnw.cmd -q -DskipTests compile`

## Reglas de UI y estaticos
- Seguir canon visual institucional (ver `docs/ESTANDAR_VISUAL_MEDIDENT.md`).
- Si hay cambios fuertes en `app.css` o `app.js`, subir `staticVersion` en `layout/page.html`.
- Usar UTF-8 en `.html`, `.js`, `.css`, `.java`, `.md`, `.properties`.
- Corregir mojibake en el mismo cambio si aparece.

## Entrega tecnica
- Cambios pequenos, limpios y trazables.
- Si archivo >500 lineas, entregar bloque anterior + bloque nuevo + ubicacion exacta.
- No entregar fragmentos ambiguos.

## Bitacora (sin duplicacion)
- Registrar detalle una sola vez en `docs/BITACORA_ACTUAL.md`.
- Registrar una sola linea resumen en `docs/BITACORA_OPERATIVA.md`.
- Historico mensual en `docs/bitacora-archivo/`.

## Skills y plugins (minimo por tarea)
- Activar 1 skill/plugin principal por dominio.
- Activar secundarios solo por cruce real.
- No cargar ni citar skills/plugins que no aplican.
- Matriz oficial: `docs/MATRIZ_ACTIVACION_SKILLS_PLUGINS.md`.

## Gate de seguridad (obligatorio en cambios sensibles)
- Si el cambio toca autenticacion, autorizacion, sesiones, SQL nativo, migraciones o secretos:
  1. Ejecutar revision con `codex-security:security-scan`.
  2. Si hay hallazgos plausibles, validar con `codex-security:validation`.
  3. Si se corrige, aplicar `codex-security:fix-finding` y volver a verificar.
- No cerrar tarea sensible sin evidencia de verificacion (hallazgos/resolucion y comando de compilacion por hitos).

## Indices oficiales
- Entrada humana: `docs/INDICE_OPERATIVO.md`.
- Ruta ultra rapida: `docs/INDICE_RUTA_RAPIDA.md`.
- Indice tecnico machine-friendly: `docs/INDICE_TECNICO_MODULOS.yaml`.
- Politica de tokens/exploracion: `docs/PROTOCOLO_TOKEN_GATING.md`.

## Regla de trabajo con el usuario
- Trabajo paso a paso.
- Priorizar coherencia del sistema sobre velocidad.
- Si una tarea toca varios modulos, revisar 1-2 archivos por iteracion.

## Anti-bloqueos y ahorro de tokens/contexto
- Preferir ruta fija por modulo antes de buscar globalmente (controller + template/servicio principal del flujo).
- Si una busqueda/comando de exploracion falla 1 vez (permisos/sandbox), no reintentar variantes costosas; cambiar de inmediato a lectura directa de archivos objetivo.
- Mantener politica de exploracion minima: 2 documentos obligatorios + 1-2 archivos nucleo + 1 busqueda dirigida maxima.
- Evitar recorridos recursivos amplios salvo ambiguedad real o auditoria.
- No abrir archivos grandes completos en primera pasada; leer bloques puntuales por metodo/endpoint/seccion.
- En cada tarea, ejecutar solo los comandos indispensables para implementar, validar y cerrar (sin pasos redundantes).
