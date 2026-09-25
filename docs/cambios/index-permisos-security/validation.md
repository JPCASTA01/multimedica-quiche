# Validación acotada de permisos visuales en Inicio

Fecha: 2026-09-25. Alcance: `HomeController.inicio` y su integración con `SecurityModelAdvice`, `layout/page.html`, `layout/sidebar.html` y las condiciones pertinentes de `layout/topbar.html`.

## Estado y límites

Revisión manual acotada del cambio, apoyada en las guías locales `codex-security:validation` y `codex-security:fix-finding`. No constituye una ejecución completa de `codex-security:security-scan`, auditoría exhaustiva ni certificación de los permisos del servidor. El plugin no está expuesto mediante herramientas en esta sesión; solo se encontraron sus guías en caché. El gate exhaustivo queda pendiente.

El preflight de `security_scan` terminó con código 0 y estado `ready`, sin capacidades desconocidas. Advirtió tres trabajadores disponibles frente a seis recomendados para cobertura exhaustiva. No se cambió configuración persistente. El alias `python` falló; el intérprete incluido en el runtime ejecutó correctamente el helper.

## Hallazgo confirmado

El controlador que atiende `/` y `/inicio` reemplazaba los atributos calculados por `SecurityModelAdvice` con `esAdmin=true` y un conjunto vacío de `modulosPermitidos`. El diff contra HEAD conserva evidencia de ambas asignaciones eliminadas en el bloque original de las líneas 69–70 de `src/main/java/com/medident/medident/controllers/HomeController.java`.

Un usuario autenticado sin rol ADMIN solo necesitaba visitar Inicio. Las expresiones `esAdmin or modulosPermitidos.contains(...)` de la navegación resultaban verdaderas independientemente de sus permisos. El efecto demostrado es visibilidad indebida de enlaces y controles; no se demostró elevación de autorizaciones del servidor ni ejecución de acciones administrativas.

## Criterios y evidencia

- [x] Ambas rutas llegan al mismo método: `@GetMapping({"/", "/inicio"})`.
- [x] La fuente de permisos legítima existe: `SecurityModelAdvice` deriva ADMIN de `ROLE_ADMIN` y módulos de autoridades `MOD_`.
- [x] El cambio elimina únicamente las dos sobrescrituras y el import de `HashSet` sin uso.
- [x] La prueba MockMvc comprueba conservación de atributos para usuario sin módulos, usuario con `MOD_PACIENTES` y administrador en ambas rutas.
- [x] La revisión del layout verifica consumo de estos atributos por sidebar y controles de Pacientes/Solicitudes de inventario del topbar.

`HomePermisosTest` ejecuta el controlador real con el advice real y repositorios simulados. El agente implementador informó que antes del cambio ambas rutas fallaban con `esAdmin` esperado `false` y obtenido `true`; esa ejecución previa no fue repetida por este revisor. Se leyeron directamente los resultados posteriores:

| Evidencia local | Resultado observado |
| --- | --- |
| `target/surefire-reports/com.medident.medident.controllers.HomePermisosTest.txt` | 2 casos, 0 fallos, 0 errores |
| `target/surefire-reports/com.medident.medident.controllers.NavegacionPermisosTemplateTest.txt` | 3 casos, 0 fallos, 0 errores |

Comandos informados por el agente implementador: `./mvnw.cmd -q -Dtest=HomePermisosTest,NavegacionPermisosTemplateTest test` y `./mvnw.cmd -q -DskipTests compile`, ambos correctos tras el cambio. La compilación fue ejecutada por el agente implementador; este revisor no la duplicó.

## Verificación de la corrección

La corrección conserva la autoridad de `SecurityModelAdvice` sobre el modelo de Inicio. La prueba de regresión cubre el punto exacto de sobrescritura y las dos entradas equivalentes. Los permisos de un administrador legítimo permanecen cubiertos. No se cambiaron autenticación, sesiones, reglas de rutas, consultas SQL ni datos.

No se verificó una sesión de navegador con cuentas reales, el renderizado completo de Thymeleaf ni todos los tipos de notificación. Las pruebas existentes de plantilla comprueban texto estático, no el HTML final. Consultas, Cirugías, agenda y el contenedor de alertas tienen reglas propias en el topbar; no se atribuye a este cambio una política nueva para esos elementos. La autorización HTTP del servidor queda fuera de esta revisión y no debe inferirse a partir de ocultar enlaces.
