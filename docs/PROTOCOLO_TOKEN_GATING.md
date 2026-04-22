# PROTOCOLO_TOKEN_GATING

Objetivo: reducir consumo de contexto/tokens sin bajar seguridad tecnica.

## Politica base (strict)
- Primera pasada: maximo 2 archivos + 1 busqueda dirigida.
- Prohibido leer archivos >500 lineas completos en primera pasada.
- Si falta contexto, abrir solo bloques puntuales.

## Politica anti-bloqueos (obligatoria)
- Preferir ruta fija por modulo antes de busquedas globales (controller + template/servicio principal).
- Si una busqueda/comando de exploracion falla una vez (permisos/sandbox), no insistir con variantes costosas.
- Aplicar fallback inmediato a lectura directa de archivos objetivo.
- Evitar recorridos recursivos amplios salvo ambiguedad real o auditoria.
- Ejecutar solo comandos indispensables para implementar, validar y cerrar la tarea.

## Politica de exploracion para agentes
1. Buscar ubicaciones (`controller`, `service`, `template`) y no volcar bloques largos.
2. Abrir solo rangos necesarios (metodo, endpoint, seccion).
3. Evitar comandos que repitan el mismo bloque varias veces.
4. Detener exploracion cuando ya exista:
   - objetivo claro
   - archivo objetivo identificado
   - riesgo principal identificado
   - validacion minima definida

## Politica de plugins/skills
- Minimo por tarea: un principal.
- Secundarios solo por cruce real de dominio.
- Referencia oficial: `docs/MATRIZ_ACTIVACION_SKILLS_PLUGINS.md`.

## Politica de bitacora
- `BITACORA_ACTUAL.md`: activa corta (10-14 dias, detalle breve).
- `BITACORA_OPERATIVA.md`: una linea por cambio importante.
- `docs/bitacora-archivo/`: historico mensual.
- Abrir historico solo ante regresion o auditoria.

## Validacion por hitos
Compilar solo en hitos funcionales:
- controller/service sensible
- seguridad/login/sesiones
- cierre de tarea

Comando oficial:
`./mvnw.cmd -q -DskipTests compile`
