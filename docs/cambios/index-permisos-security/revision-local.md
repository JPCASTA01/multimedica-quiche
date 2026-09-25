# INDEX: verificación local de permisos (2026-09-25)

## Alcance y resultado

Corrección local de `HomeController.inicio()` para `/` y `/inicio`: eliminación de `model.addAttribute("esAdmin", true)` y `model.addAttribute("modulosPermitidos", new HashSet<String>())`, además del import sin uso. El modelo conserva los atributos calculados por `SecurityModelAdvice` a partir de `Authentication`. No se cambian autoridades, filtros, sesiones, consultas SQL ni rutas de autorización.

El fallo confirmado es de presentación de accesos. La asignación del modelo no modifica las autoridades de Spring Security; esta revisión no demuestra un bypass de los endpoints. No se atribuye acceso administrativo efectivo al usuario por mostrar enlaces.

## Evidencia

- Antes del cambio, `HomePermisosTest` falló en ambas rutas: `Model attribute 'esAdmin' expected:<false> but was:<true>`.
- Después, ambas rutas conservan los permisos de tres perfiles: usuario sin módulos, usuario con PACIENTES y ADMIN.
- La prueba también renderiza las plantillas reales `layout/sidebar` y `layout/topbar` con el modelo devuelto: Inicio permanece; Emergencia y solicitudes de inventario se ocultan para los perfiles sin esos permisos; Pacientes depende de su permiso y ADMIN mantiene los tres accesos.
- `./mvnw.cmd -q "-Dtest=HomePermisosTest,NavegacionPermisosTemplateTest" test`: cinco pruebas, cero fallos/errores. Reportes locales en `target/surefire-reports/`.
- `./mvnw.cmd -q -DskipTests compile`: código de salida 0 antes de ampliar las aserciones de renderizado; la ejecución posterior de test recompiló correctamente las pruebas ampliadas.

## Estado del gate formal

Se localizaron y consultaron las instrucciones en caché de `codex-security:security-scan`; el preflight devolvió `ready` con capacidad limitada a tres trabajadores. El agente encargado de continuar se interrumpió por límite de uso y no produjo el informe formal. El plugin no figura instalado ni expone herramientas en la sesión.

Este documento es evidencia de revisión local y regresión, no un informe final del workflow Codex Security. El gate formal sigue pendiente; no se declara aprobado ni se infiere que la instrucción del usuario de continuar lo haya dispensado. No se desplegó ni se probó con una sesión productiva.
