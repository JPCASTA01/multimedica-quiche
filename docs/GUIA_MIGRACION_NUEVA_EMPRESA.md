# GUIA_MIGRACION_NUEVA_EMPRESA

Guia ejecutable para duplicar el sistema por empresa, adaptar configuracion/branding y dejarlo listo para pruebas locales y salida a produccion.

## 1) Objetivo y alcance

### Si cubre
- Adaptacion por empresa de branding, variables de entorno, storage, correo, seed y validacion operativa.
- Flujo completo de pruebas locales para confirmar funcionamiento base antes de produccion.
- Checklist de salida a produccion en Render + Supabase con rollback simple.

### No cubre
- Multitenancy.
- Renombrar namespaces internos (`com.medident...` y `medident.*` se mantienen).
- Refactor mayor de arquitectura.

## 2) Datos de entrada obligatorios (nueva empresa)

Completar antes de cambiar codigo/configuracion:

- Nombre comercial.
- Nombre corto para UI.
- Dominio principal.
- Correo remitente (`from`) y nombre remitente.
- Ubicacion por defecto de agenda.
- Direccion de clinica para seed.
- Ruta/logo institucional.
- Ruta/favicon institucional.

Plantilla sugerida:

```env
NUEVA_EMPRESA_NOMBRE=
NUEVA_EMPRESA_NOMBRE_CORTO=
NUEVA_EMPRESA_DOMINIO=
NUEVA_EMPRESA_EMAIL_FROM=
NUEVA_EMPRESA_EMAIL_FROM_NAME=
NUEVA_EMPRESA_AGENDA_UBICACION=
NUEVA_EMPRESA_DIRECCION=
NUEVA_EMPRESA_LOGO_PATH=
NUEVA_EMPRESA_FAVICON_PATH=
```

## 3) Adaptacion tecnica minima

### 3.1 Branding UI
- Revisar y adaptar:
  - `src/main/resources/templates/layout/page.html`
  - `src/main/resources/templates/login.html`
  - `src/main/resources/templates/layout/topbar.html`
- Actualizar:
  - Titulo HTML.
  - Favicon.
  - Logo.
  - Textos institucionales visibles al usuario.
- Si el cambio visual es fuerte en `app.css` o `app.js`, subir `staticVersion` en `layout/page.html`.

### 3.2 Configuracion y entorno
- Revisar y adaptar:
  - `.env` (tomar base de `.env.example`)
  - `src/main/resources/application-dev.properties`
  - `src/main/resources/application-prod.properties`
- Ajustar valores institucionales:
  - `MEDIDENT_MAIL_*`
  - `RESEND_*`
  - `MEDIDENT_AGENDA_UBICACION_DEFAULT`
  - `app.seed.clinica.nombre`
  - `app.seed.clinica.direccion`
- Validar que no queden credenciales, dominio, correo o branding de la empresa anterior.

### 3.3 Storage (Supabase)
- Confirmar `SUPABASE_URL` y `SUPABASE_SERVICE_ROLE_KEY` de la nueva empresa.
- Confirmar buckets (o crear equivalentes):
  - `SUPABASE_BUCKET_PACIENTES`
  - `SUPABASE_BUCKET_CIRUGIAS`
  - `SUPABASE_BUCKET_FARMACIA`
  - `SUPABASE_BUCKET_SISTEMA`
- Confirmar limites:
  - `SUPABASE_SIGNED_URL_DURATION_SECONDS`
  - `SUPABASE_MAX_FILE_SIZE_BYTES`

## 4) Pruebas locales paso a paso

### 4.1 Preparar entorno local
1. Clonar/copiar el proyecto a una carpeta nueva por empresa.
2. Levantar PostgreSQL local:

```powershell
docker compose up -d
```

3. Verificar que el perfil para pruebas sea `dev`:

```env
SPRING_PROFILES_ACTIVE=dev
```

4. Crear `.env` local (base `.env.example`) con valores minimos de prueba.

### 4.2 Compilar por hitos

Comando oficial:

```powershell
./mvnw.cmd -q -DskipTests compile
```

Hitos recomendados:
- Hito 1: tras branding y variables base.
- Hito 2: tras ajustes de correo/storage.
- Hito 3: cierre de tarea de adaptacion.

### 4.3 Arranque local

```powershell
./mvnw.cmd spring-boot:run
```

### 4.4 Smoke test funcional minimo
- Login y logout.
- Navegacion de modulos principales.
- Pacientes (listado y busqueda).
- Habitaciones/Emergencia (flujo basico de detalle).
- Farmacia (listado y carga basica).
- Contabilidad (abrir reporte base).
- Subida de archivo en flujo que aplique.
- Correo (si `MEDIDENT_MAIL_ENABLED=true`).

## 5) Produccion (Render + Supabase)

### 5.1 Variables obligatorias

Minimo esperado:

```env
SPRING_PROFILES_ACTIVE=prod
PORT=8080

DB_URL=
DB_USER=
DB_PASSWORD=

SUPABASE_URL=
SUPABASE_SERVICE_ROLE_KEY=
SUPABASE_STORAGE_ENABLED=true
SUPABASE_SIGNED_URL_DURATION_SECONDS=300
SUPABASE_MAX_FILE_SIZE_BYTES=10485760

MEDIDENT_MAIL_ENABLED=true
MEDIDENT_MAIL_PROVIDER=resend
MEDIDENT_MAIL_FROM=
RESEND_API_KEY=
RESEND_BASE_URL=https://api.resend.com
RESEND_FROM_EMAIL=
RESEND_FROM_NAME=
MEDIDENT_AGENDA_UBICACION_DEFAULT=

JPA_DDL_AUTO=validate
APP_SEED_ADMIN_PASSWORD=
```

### 5.2 Reglas de seguridad minima
- `app.seed.enabled=false` en produccion.
- `JPA_DDL_AUTO=validate` recomendado para entorno estable.
- Cookies de sesion seguras activas (ya configuradas en `application-prod.properties`).
- No compartir credenciales entre empresas.

### 5.3 Verificacion pre go-live
- Compile exitoso.
- Login/logout en ambiente productivo.
- Lectura/escritura DB correcta.
- Carga/descarga de archivos en buckets correctos.
- Envio de correo con dominio remitente correcto.
- Validacion visual de logos, favicon y nombre de empresa.

### 5.4 Rollback operativo
1. Mantener backup DB previo al despliegue.
2. Mantener copia de variables previas.
3. Si falla post-deploy: revertir release + restaurar variables + validar login.
4. Si hubo cambio de datos, ejecutar restauracion DB segun procedimiento operativo.

## 6) Riesgos frecuentes y mitigacion

- Cache de estaticos: si se cambia fuerte `app.css`/`app.js`, subir `staticVersion`.
- Mojibake/UTF-8: revisar textos visibles y exportes PDF/Excel.
- Credenciales cruzadas: separar secretos por empresa y entorno.
- Correo/dominio incorrecto: validar `MEDIDENT_MAIL_FROM` y `RESEND_FROM_*` antes de go-live.
- Buckets incorrectos: validar nombres y permisos antes de pruebas funcionales.

## 7) Checklist Go/No-Go (firmable)

Marcar `OK` antes de autorizar salida:

- [ ] Branding actualizado (logo, favicon, titulo, textos institucionales).
- [ ] `.env` local y variables prod de nueva empresa validadas.
- [ ] No existen secretos o dominios de empresa anterior.
- [ ] Compile por hitos completado (`./mvnw.cmd -q -DskipTests compile`).
- [ ] Smoke test local completado (login, modulos, archivos, correo segun aplique).
- [ ] Supabase (URL, key, buckets y limites) validado.
- [ ] Correo transaccional validado en entorno objetivo.
- [ ] Backup y plan de rollback confirmados.
- [ ] Aprobacion tecnica final registrada.

## 8) Bitacora obligatoria por cambio

Para cada cambio importante de adaptacion:

- Registrar detalle en `docs/BITACORA_ACTUAL.md` (una sola entrada).
- Registrar solo una linea resumen en `docs/BITACORA_OPERATIVA.md`.
- No duplicar bloques largos entre ambas bitacoras.

## 9) Comandos de referencia rapida

```powershell
# Levantar DB local
docker compose up -d

# Compilar (hito)
./mvnw.cmd -q -DskipTests compile

# Ejecutar app local
./mvnw.cmd spring-boot:run
```
