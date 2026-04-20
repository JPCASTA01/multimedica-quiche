[CmdletBinding()]
param(
    [Parameter(Mandatory = $true)]
    [string]$BackupArchivePath,
    [string]$ConfigPath = "",
    [string]$TargetRoot = "",
    [switch]$SkipDatabaseRestore,
    [switch]$UploadFilesToSupabase
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

if ([string]::IsNullOrWhiteSpace($ConfigPath)) {
    $scriptRoot = if (-not [string]::IsNullOrWhiteSpace($PSScriptRoot)) { $PSScriptRoot } else { Split-Path -Parent $MyInvocation.MyCommand.Path }
    $ConfigPath = Join-Path $scriptRoot "backup.config.json"
}

function Write-Log {
    param(
        [ValidateSet("INFO", "WARN", "ERROR")]
        [string]$Level,
        [string]$Message
    )

    $timestamp = Get-Date -Format "yyyy-MM-dd HH:mm:ss"
    $line = "[$timestamp][$Level] $Message"
    Write-Host $line
    Add-Content -Path $script:LogFilePath -Value $line -Encoding UTF8
}

function Require-Env {
    param([string[]]$Names)
    foreach ($name in $Names) {
        if ([string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($name))) {
            throw "Variable de entorno requerida no definida: $name"
        }
    }
}

function Disable-ProblematicProxy {
    foreach ($name in @("HTTP_PROXY", "HTTPS_PROXY", "ALL_PROXY", "http_proxy", "https_proxy", "all_proxy")) {
        $value = [Environment]::GetEnvironmentVariable($name)
        if (-not [string]::IsNullOrWhiteSpace($value)) {
            Remove-Item -Path ("Env:{0}" -f $name) -ErrorAction SilentlyContinue
        }
    }
}

function Parse-JdbcUrl {
    param([string]$JdbcUrl)

    if ($JdbcUrl -notmatch "^jdbc:postgresql://(?<host>[^:/?]+)(:(?<port>\d+))?/(?<db>[^?]+)(\?(?<query>.*))?$") {
        throw "DB_URL no tiene formato JDBC PostgreSQL esperado: $JdbcUrl"
    }

    $params = @{}
    $query = $Matches["query"]
    if (-not [string]::IsNullOrWhiteSpace($query)) {
        foreach ($pair in $query.Split("&", [System.StringSplitOptions]::RemoveEmptyEntries)) {
            $kv = $pair.Split("=", 2)
            if ($kv.Count -eq 2) {
                $params[$kv[0]] = [System.Uri]::UnescapeDataString($kv[1])
            }
        }
    }

    return @{
        Host = $Matches["host"]
        Port = if ([string]::IsNullOrWhiteSpace($Matches["port"])) { "5432" } else { $Matches["port"] }
        Database = $Matches["db"]
        Query = $params
    }
}

function Resolve-DbTool {
    param([string]$ToolName)
    $cmd = Get-Command $ToolName -ErrorAction SilentlyContinue
    if ($null -ne $cmd) { return $cmd.Source }

    $candidate = Get-ChildItem -Path "C:\Program Files\PostgreSQL" -Recurse -File -Filter ("{0}.exe" -f $ToolName) -ErrorAction SilentlyContinue |
        Where-Object { $_.FullName -match "\\bin\\" } |
        Sort-Object FullName -Descending |
        Select-Object -First 1
    if ($null -eq $candidate) {
        throw "$ToolName no encontrado en PATH ni en C:\Program Files\PostgreSQL\*\bin."
    }
    return $candidate.FullName
}

function Resolve-ArchiveTool {
    $cmd = Get-Command 7z -ErrorAction SilentlyContinue
    if ($null -ne $cmd) { return $cmd.Source }

    $candidates = @(
        "C:\Program Files\7-Zip\7z.exe",
        "C:\Program Files\7-Zip\7zz.exe",
        "C:\Program Files\7-Zip\7za.exe"
    )
    foreach ($candidate in $candidates) {
        if (Test-Path $candidate) { return $candidate }
    }

    throw "7z no encontrado en PATH ni en C:\Program Files\7-Zip."
}

function Convert-ToUrlPath {
    param([string]$Path)
    return ($Path.Split("/") | ForEach-Object { [System.Uri]::EscapeDataString($_) }) -join "/"
}

function Validate-Checksum {
    param(
        [string]$ArchivePath,
        [string]$ShaPath
    )

    if (-not (Test-Path $ShaPath)) {
        throw "No se encontro checksum: $ShaPath"
    }

    $line = (Get-Content -Path $ShaPath -TotalCount 1 -Encoding UTF8).Trim()
    if ([string]::IsNullOrWhiteSpace($line)) {
        throw "Checksum vacio en $ShaPath"
    }

    $expected = $line.Split(" ", [System.StringSplitOptions]::RemoveEmptyEntries)[0].ToLowerInvariant()
    $actual = (Get-FileHash -Path $ArchivePath -Algorithm SHA256).Hash.ToLowerInvariant()

    if ($expected -ne $actual) {
        throw "Checksum invalido. Esperado: $expected, actual: $actual"
    }
}

function Upload-FilesToSupabase {
    param(
        [string]$SourceRoot,
        [string[]]$Buckets,
        [string]$SupabaseUrl,
        [string]$ServiceRoleKey
    )

    $headers = @{
        apikey = $ServiceRoleKey
        Authorization = "Bearer $ServiceRoleKey"
        "x-upsert" = "true"
    }

    $uploaded = 0
    foreach ($bucket in $Buckets) {
        $bucketDir = Join-Path $SourceRoot $bucket
        if (-not (Test-Path $bucketDir)) {
            Write-Log -Level "WARN" -Message "Bucket no encontrado en respaldo extraido: $bucket"
            continue
        }

        $files = Get-ChildItem -Path $bucketDir -File -Recurse
        foreach ($file in $files) {
            $relativePath = [System.IO.Path]::GetRelativePath($bucketDir, $file.FullName).Replace("\", "/")
            $encodedPath = Convert-ToUrlPath -Path $relativePath
            $uploadUrl = "$SupabaseUrl/storage/v1/object/$bucket/$encodedPath"

            Invoke-RestMethod -Method Post -Uri $uploadUrl -Headers $headers -InFile $file.FullName -ContentType "application/octet-stream" | Out-Null
            $uploaded++
        }
    }

    return $uploaded
}

if (-not (Test-Path $BackupArchivePath)) {
    throw "No existe el archivo de backup: $BackupArchivePath"
}

$config = Get-Content -Path $ConfigPath -Raw -Encoding UTF8 | ConvertFrom-Json
if ([string]::IsNullOrWhiteSpace($TargetRoot)) {
    $TargetRoot = Join-Path $config.backupRootLocal ("restore-{0}" -f (Get-Date -Format "yyyyMMdd-HHmmss"))
}

$logsDir = Join-Path $config.backupRootLocal "logs"
New-Item -ItemType Directory -Force -Path $TargetRoot, $logsDir | Out-Null
$script:LogFilePath = Join-Path $logsDir ("restore-{0}.log" -f (Get-Date -Format "yyyy-MM-dd"))
if (-not (Test-Path $script:LogFilePath)) {
    New-Item -ItemType File -Path $script:LogFilePath -Force | Out-Null
}

$extractDir = Join-Path $TargetRoot "extracted"
$restoreFilesDir = Join-Path $TargetRoot "files"
$reportPath = Join-Path $TargetRoot "restore-report.json"
$archiveName = [System.IO.Path]::GetFileNameWithoutExtension($BackupArchivePath)
$shaPath = Join-Path (Split-Path -Parent $BackupArchivePath) ("{0}.sha256" -f $archiveName)

$report = [ordered]@{
    backupArchive = $BackupArchivePath
    startedAt = (Get-Date).ToString("o")
    restoredDatabase = $false
    restoredFilesLocally = 0
    uploadedFilesToSupabase = 0
    status = "IN_PROGRESS"
}

try {
    Write-Log -Level "INFO" -Message "Inicio restauracion desde: $BackupArchivePath"
    Disable-ProblematicProxy
    Require-Env -Names @("BACKUP_ENCRYPTION_PASSWORD")

    Validate-Checksum -ArchivePath $BackupArchivePath -ShaPath $shaPath
    Write-Log -Level "INFO" -Message "Checksum validado correctamente."

    $sevenZip = Resolve-ArchiveTool
    New-Item -ItemType Directory -Force -Path $extractDir, $restoreFilesDir | Out-Null

    Write-Log -Level "INFO" -Message "Descifrando y extrayendo backup..."
    & $sevenZip @(
        "x",
        ("-p{0}" -f [Environment]::GetEnvironmentVariable("BACKUP_ENCRYPTION_PASSWORD")),
        "-y",
        ("-o{0}" -f $extractDir),
        $BackupArchivePath
    )
    if ($LASTEXITCODE -ne 0) {
        throw "7z fallo al extraer con codigo $LASTEXITCODE"
    }

    $dbDumpPath = Join-Path $extractDir "database\medident.dump"
    if (-not $SkipDatabaseRestore) {
        Require-Env -Names @("DB_URL", "DB_USER", "DB_PASSWORD")
        if (-not (Test-Path $dbDumpPath)) {
            throw "No se encontro dump de base de datos en: $dbDumpPath"
        }

        $pgRestoreExe = Resolve-DbTool -ToolName "pg_restore"
        $dbUrl = [Environment]::GetEnvironmentVariable("RESTORE_DB_URL")
        if ([string]::IsNullOrWhiteSpace($dbUrl)) { $dbUrl = [Environment]::GetEnvironmentVariable("DB_URL") }
        $dbUser = [Environment]::GetEnvironmentVariable("RESTORE_DB_USER")
        if ([string]::IsNullOrWhiteSpace($dbUser)) { $dbUser = [Environment]::GetEnvironmentVariable("DB_USER") }
        $dbPassword = [Environment]::GetEnvironmentVariable("RESTORE_DB_PASSWORD")
        if ([string]::IsNullOrWhiteSpace($dbPassword)) { $dbPassword = [Environment]::GetEnvironmentVariable("DB_PASSWORD") }
        $jdbc = Parse-JdbcUrl -JdbcUrl $dbUrl

        $env:PGPASSWORD = $dbPassword
        if ($jdbc.Query.ContainsKey("sslmode")) {
            $env:PGSSLMODE = $jdbc.Query["sslmode"]
        }

        Write-Log -Level "INFO" -Message "Restaurando base de datos PostgreSQL..."
        & $pgRestoreExe @(
            "--host", $jdbc.Host,
            "--port", $jdbc.Port,
            "--username", $dbUser,
            "--dbname", $jdbc.Database,
            "--clean",
            "--if-exists",
            "--no-owner",
            "--no-privileges",
            $dbDumpPath
        )
        if ($LASTEXITCODE -ne 0) {
            throw "pg_restore fallo con codigo $LASTEXITCODE"
        }
        Remove-Item Env:PGPASSWORD -ErrorAction SilentlyContinue
        Remove-Item Env:PGSSLMODE -ErrorAction SilentlyContinue

        $report.restoredDatabase = $true
    } else {
        Write-Log -Level "WARN" -Message "Se omitio restauracion de base de datos por parametro."
    }

    $supabaseSource = Join-Path $extractDir "supabase-storage"
    if (Test-Path $supabaseSource) {
        Write-Log -Level "INFO" -Message "Restaurando archivos de buckets a carpeta local..."
        Copy-Item -Path (Join-Path $supabaseSource "*") -Destination $restoreFilesDir -Recurse -Force
        $restoredFiles = (Get-ChildItem -Path $restoreFilesDir -File -Recurse | Measure-Object).Count
        $report.restoredFilesLocally = [int]$restoredFiles
    } else {
        Write-Log -Level "WARN" -Message "No existe carpeta supabase-storage en backup extraido."
    }

    if ($UploadFilesToSupabase) {
        Require-Env -Names @("SUPABASE_URL", "SUPABASE_SERVICE_ROLE_KEY")
        $supabaseUrl = [Environment]::GetEnvironmentVariable("SUPABASE_URL").TrimEnd("/")
        $serviceRoleKey = [Environment]::GetEnvironmentVariable("SUPABASE_SERVICE_ROLE_KEY")
        $uploaded = Upload-FilesToSupabase -SourceRoot $restoreFilesDir -Buckets $config.supabaseBuckets -SupabaseUrl $supabaseUrl -ServiceRoleKey $serviceRoleKey
        $report.uploadedFilesToSupabase = [int]$uploaded
        Write-Log -Level "INFO" -Message "Archivos re-subidos a Supabase: $uploaded"
    }

    $report.status = "SUCCESS"
    $report.finishedAt = (Get-Date).ToString("o")
    $report | ConvertTo-Json -Depth 10 | Set-Content -Path $reportPath -Encoding UTF8
    Write-Log -Level "INFO" -Message "Restauracion completada correctamente."
    exit 0
}
catch {
    $report.status = "FAILED"
    $report.error = $_.Exception.Message
    $report.finishedAt = (Get-Date).ToString("o")
    $report | ConvertTo-Json -Depth 10 | Set-Content -Path $reportPath -Encoding UTF8
    Write-Log -Level "ERROR" -Message ("Restauracion fallo: {0}" -f $_.Exception.Message)
    exit 2
}
