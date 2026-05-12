# Backup Semanal Completo - Multimedica Quiche

Este modulo implementa respaldo semanal con:
- Dump de PostgreSQL (`pg_dump` formato custom).
- Export de archivos de Supabase Storage (buckets clinicos).
- Empaquetado cifrado AES-256 (`7z`), checksum SHA-256 y manifiesto.
- Copia automatica a OneDrive y retencion diaria/semanal/mensual.
- Publicacion opcional 100% internet a OneDrive via `rclone` (sin OneDrive Desktop).

## Modo recomendado actual (rapido y estable)
- `storageOnly=true` en `backup.config.json`.
- DB queda respaldada por mecanismos nativos de Supabase (PITR/Backups).
- Este script respalda semanalmente los buckets/documentos a OneDrive.

## Archivos
- `backup.config.json`: parametros no sensibles.
- `backup.ps1`: genera respaldo completo.
- `restore.ps1`: valida y restaura.
- `install-scheduled-task.ps1`: registra tarea semanal de Windows.
- `setup-rclone-onedrive.ps1`: guia setup de OneDrive API con `rclone`.

## Requisitos en el host
- Windows con PowerShell 5.1+.
- `pg_dump` y `pg_restore` en `PATH`.
- `7z` en `PATH` (7-Zip CLI).
- OneDrive instalado y sincronizando en:
  - `C:\Users\JoseC\OneDrive\Backups\Multimedica Quiche`

## Modo servidor 24/7 (sin PC encendida): OneDrive por internet con rclone
1. Ejecutar setup guiado:
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\ops\backup\setup-rclone-onedrive.ps1
```
2. En `backup.config.json` activar:
```json
"cloudCopy": {
  "enabled": true,
  "provider": "onedrive-rclone",
  "rcloneRemote": "onedrive-medident:Multimedica Quiche/backups"
}
```
3. Verificar remote:
```powershell
rclone lsd onedrive-medident:
```
4. Ejecutar backup normal. El script subira artefactos por API a OneDrive.

## Variables de entorno obligatorias (secretos)
Definirlas en el sistema (no en Git):
- `DB_URL`
- `DB_USER`
- `DB_PASSWORD`
- `SUPABASE_URL`
- `SUPABASE_SERVICE_ROLE_KEY`
- `BACKUP_ENCRYPTION_PASSWORD`

Opcionales recomendadas para backup/restore sin pooler:
- `BACKUP_DB_URL`, `BACKUP_DB_USER`, `BACKUP_DB_PASSWORD`
- `RESTORE_DB_URL`, `RESTORE_DB_USER`, `RESTORE_DB_PASSWORD`

## Estructura de salida
- Local (`backupRootLocal`):
  - `archives\medident-backup-YYYYMMDD-HHmmss.7z`
  - `archives\medident-backup-YYYYMMDD-HHmmss.sha256`
  - `manifests\medident-backup-YYYYMMDD-HHmmss.manifest.json`
  - `logs\YYYY-MM-DD.log`
- OneDrive (`backupRootOneDrive`):
  - `archives\...`
  - `manifests\...`
  - `logs\...`

## Ejecucion manual
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\ops\backup\backup.ps1
```

Modo prueba (sin cifrar/subir):
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\ops\backup\backup.ps1 -DryRun
```

## Programacion automatica semanal (sabado 01:00)
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\ops\backup\install-scheduled-task.ps1
```

## Restauracion
Restauracion completa (DB + archivos a carpeta local):
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\ops\backup\restore.ps1 -BackupArchivePath "C:\Users\JoseC\OneDrive\Backups\Multimedica Quiche\archives\medident-backup-YYYYMMDD-HHmmss.7z"
```

Solo archivos (sin DB):
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\ops\backup\restore.ps1 -BackupArchivePath "C:\...\medident-backup-YYYYMMDD-HHmmss.7z" -SkipDatabaseRestore
```

Restaurar y re-subir archivos a Supabase:
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\ops\backup\restore.ps1 -BackupArchivePath "C:\...\medident-backup-YYYYMMDD-HHmmss.7z" -UploadFilesToSupabase
```

## Validacion operativa minima
1. Ejecutar `backup.ps1` manualmente y confirmar artefacto cifrado en OneDrive.
2. Validar checksum (`.sha256`) contra el archivo `.7z`.
3. Ejecutar `restore.ps1` en entorno de ensayo.
4. Confirmar acceso a tablas criticas y presencia de documentos.

## Seguridad importante
- Rotar inmediatamente secretos expuestos previamente (`DB_PASSWORD` y `SUPABASE_SERVICE_ROLE_KEY`).
- No almacenar secretos en `backup.config.json`.
- Probar restauracion al menos una vez por mes.
- Para `pg_dump`, preferir host directo de Postgres (no pooler) usando `BACKUP_DB_URL`.
