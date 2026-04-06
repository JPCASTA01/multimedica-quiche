# CHECKLIST — MEDIDENT Spring Security Auditor

## Login
- Login protegido
- Mensajes adecuados
- Sin fugas innecesarias
- Rate limiting evaluado si aplica
- Logout correcto

## Roles y permisos
- Ruta protegida en backend
- Restricción por rol correcta
- Sin acceso por URL directa
- Thymeleaf alineado con backend
- Operaciones sensibles protegidas

## Sesiones
- Timeout correcto
- Máximo de sesiones correcto por rol
- Comportamiento al exceder sesiones correcto
- Mensaje consistente
- Sesiones inválidas bien manejadas

## Horarios
- Restricción aplicada en backend
- Zona horaria validada
- Días/turnos validados
- Sin bypass por URL
- Mensajes claros

## Auditoría
- Eventos sensibles identificados
- Logs útiles pero no invasivos
- Sin contraseñas/tokens/datos clínicos innecesarios
- Usuario + fecha + acción + resultado registrados cuando aplique

## MEDIDENT
- Seguridad sin romper operación hospitalaria
- ADMIN bien restringido para acciones críticas
- Reportes sensibles protegidos
- Exportaciones sensibles protegidas