# Regresión del historial en PostgreSQL

Evidencia local: PostgreSQL 18.3 aislado, escuchando solamente en `127.0.0.1:55438`. Las pruebas usan tablas temporales por conexión; no acceden a producción.

## Reproducción y resultado

- Antes: 6 pruebas, 5 errores y 1 correcta (Farmacia General). PostgreSQL respondió `ERROR: trailing junk after parameter at or near "$2UNION"`.
- Después: 32 pruebas correctas, sin errores ni omisiones: 6 PostgreSQL, 19 integración de solicitudes y 7 de plantillas.
- La compilación `./mvnw.cmd -q -DskipTests compile` finalizó correctamente.
- Logs locales: `target/historial-postgres-antes.log` y `target/historial-postgres-despues.log`.
- Codex Security no está disponible; su gate sigue pendiente. No se ha desplegado.

```powershell
./mvnw.cmd -q "-Dtest=InventarioHistorialPostgresTest,InventarioSolicitudIntegrationTest,InventarioSolicitudTemplateTest,InventarioRequerimientoHistorialTemplateTest" "-Dinventario.test.postgres=true" test
```

La prueba PostgreSQL requiere una instancia local aislada, base `postgres`, usuario de prueba `codex_historial` y puerto `55438`. El indicador optativo evita conectarse a una base no preparada en ejecuciones habituales; las pruebas H2 continúan disponibles.

## Cambio del servicio

Archivo: `src/main/java/com/medident/medident/services/InventarioHistorialService.java`, método `listar`, ensamblado de `sql` antes de `UNION ALL`.

Anterior:

```java
        String sql = requerimientos + """
            UNION ALL
```

Nuevo:

```java
        // PostgreSQL rewrites JDBC parameters to $n; keep UNION separate from the destination parameter.
        String sql = requerimientos + "\n" + """
            UNION ALL
```

Los filtros y sus valores enlazados permanecen iguales. Se separa el marcador JDBC de la siguiente palabra SQL.

## Inserción en bitácora de más de 500 líneas

Archivo: `docs/BITACORA_ACTUAL.md`, línea 1, inserción tras el título y antes de la entrada del 17 de septiembre.

Anterior:

```markdown
# BITACORA_ACTUAL

### 2026-09-17 - Historial unificado y devolución única en inventarios hijos
```

Nuevo:

```markdown
# BITACORA_ACTUAL

### 2026-09-18 - Corrección del acceso al historial de inventarios hijos
- Causa reproducida en PostgreSQL 18.3 local: el filtro de destino terminaba en un parámetro JDBC y se concatenaba directamente con UNION ALL. El driver generaba `$2UNION`, rechazado con `trailing junk after parameter`; el padre no agregaba ese filtro y sí funcionaba. H2 no había detectado la incompatibilidad.
- Se agrega un salto de línea explícito al ensamblar la consulta en InventarioHistorialService. El manejador general redirigía a la página anterior ante el error SQL; Enfermería/Sala reutilizaban el título de error de stock. No se modifican existencias, permisos ni datos productivos.
- Se incorpora InventarioHistorialPostgresTest: seis casos ejecutables mediante -Dinventario.test.postgres=true contra una instancia aislada en 127.0.0.1:55438, usuario codex_historial, con tablas temporales por conexión. Cubren cuatro hijos, padre, estados, aislamiento, paginación y conservación del rechazo oculto. Antes del arreglo fallaron cinco casos y pasó el del padre.
- Compilación correcta y 32 pruebas aprobadas (6 PostgreSQL, 19 integración y 7 plantillas), documentadas en docs/verificacion/historial-postgres-2026-09-18.md. Instancia temporal detenida al finalizar. Codex Security permanece no disponible; gate pendiente. Sin despliegue.

### 2026-09-17 - Historial unificado y devolución única en inventarios hijos
```
