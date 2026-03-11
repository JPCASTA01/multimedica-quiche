# MEDIDENT

Sistema de gestión clínica/hospitalaria desarrollado con:

- Java 21
- Spring Boot 3.3
- Thymeleaf
- Spring Security
- PostgreSQL

## Perfiles

### Desarrollo local
Usa por defecto el perfil `dev`.

Archivos:
- `src/main/resources/application.properties`
- `src/main/resources/application-dev.properties`

### Producción
Usa el perfil `prod`.

Archivo:
- `src/main/resources/application-prod.properties`

## Variables de entorno para producción

Definir en Render:

- `SPRING_PROFILES_ACTIVE=prod`
- `DB_URL=jdbc:postgresql://HOST:5432/postgres`
- `DB_USER=postgres`
- `DB_PASSWORD=TU_PASSWORD`

## Build local

```bash
mvn clean package -DskipTests