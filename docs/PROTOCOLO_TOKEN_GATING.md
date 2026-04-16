# PROTOCOLO_TOKEN_GATING

Objetivo: reducir consumo de tokens sin perder seguridad tecnica en un sistema en produccion.

## Flujo estandar por tarea
1. Identificar dominio principal (seguridad, clinico, UI, reportes, exportaciones).
2. Leer `docs/INDICE_OPERATIVO.md` y `docs/BITACORA_OPERATIVA.md`.
3. Abrir maximo 1-2 archivos nucleo del modulo.
4. Si falta contexto, abrir bloques dirigidos en archivos grandes (>500 lineas).
5. Solo abrir `docs/BITACORA_ACTUAL.md` completo cuando exista:
- impacto cruzado entre modulos,
- investigacion de regresion,
- duda historica de decisiones previas.

## Stop conditions (detener exploracion)
Detener lectura adicional cuando ya se cumpla todo:
- objetivo del cambio claro,
- archivo exacto de modificacion identificado,
- riesgo principal identificado,
- validacion minima definida.

Si no se cumple alguno, abrir solo 1 archivo adicional relevante y re-evaluar.

## Politica de compilacion por hitos
No compilar por microajustes. Compilar por hito funcional:
- cambios sensibles en controller/service,
- cambios de seguridad/login/sesiones,
- cierre de tarea antes de entrega.

Comando oficial:
`./mvnw.cmd -q -DskipTests compile`

## Checklist rapido pre-entrega
- se mantuvo compatibilidad `com.medident...` y `medident.*`.
- no se alteraron rutas de seguridad sin validacion explicita.
- se reviso impacto UI contra estandar visual si aplica.
- se definio validacion funcional minima por modulo.
