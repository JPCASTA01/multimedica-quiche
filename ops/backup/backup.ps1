[CmdletBinding()]
param(
    [string]$ConfigPath = "",
    [switch]$DryRun,
    [switch]$ForceFullBackup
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
    # Evita proxy local roto (ej. 127.0.0.1:9) que bloquea Graph/Supabase en tareas programadas.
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

function Get-SupabaseList {
    param(
        [string]$BaseUrl,
        [string]$Bucket,
        [string]$Prefix,
        [hashtable]$Headers
    )

    $endpoint = "$BaseUrl/storage/v1/object/list/$Bucket"
    $body = @{
        prefix = $Prefix
        limit = 1000
        offset = 0
        sortBy = @{
            column = "name"
            order = "asc"
        }
    } | ConvertTo-Json -Depth 5

    $result = Invoke-RestMethod -Method Post -Uri $endpoint -Headers $Headers -Body $body -ContentType "application/json"
    if ($null -eq $result) { return @() }
    return @($result)
}

function Export-SupabaseBucket {
    param(
        [string]$BaseUrl,
        [string]$Bucket,
        [string]$BucketOutputDir,
        [hashtable]$Headers
    )

    $queue = [System.Collections.Generic.Queue[string]]::new()
    $queue.Enqueue("")
    $downloaded = [System.Collections.Generic.HashSet[string]]::new()
    $filesCount = 0

    while ($queue.Count -gt 0) {
        $prefix = $queue.Dequeue()
        $items = Get-SupabaseList -BaseUrl $BaseUrl -Bucket $Bucket -Prefix $prefix -Headers $Headers

        foreach ($item in $items) {
            $isFolder = [string]::IsNullOrWhiteSpace([string]$item.id)
            if ($isFolder) {
                $folderName = [string]$item.name
                if (-not [string]::IsNullOrWhiteSpace($folderName)) {
                    $nextPrefix = if ([string]::IsNullOrWhiteSpace($prefix)) { $folderName } else { "$prefix/$folderName" }
                    $queue.Enqueue($nextPrefix)
                }
                continue
            }

            $name = [string]$item.name
            if ([string]::IsNullOrWhiteSpace($name)) { continue }
            $objectPath = if ([string]::IsNullOrWhiteSpace($prefix)) { $name } else { "$prefix/$name" }
            if (-not $downloaded.Add($objectPath)) { continue }

            $encodedPath = Convert-ToUrlPath -Path $objectPath
            $downloadUrl = "$BaseUrl/storage/v1/object/$Bucket/$encodedPath"
            $targetFile = Join-Path $BucketOutputDir $objectPath
            $targetDir = Split-Path $targetFile -Parent
            New-Item -ItemType Directory -Force -Path $targetDir | Out-Null

            Invoke-WebRequest -Method Get -Uri $downloadUrl -Headers $Headers -OutFile $targetFile | Out-Null
            $filesCount++
        }
    }

    return $filesCount
}

function Get-BackupDateFromArchive {
    param([string]$ArchiveName)
    if ($ArchiveName -match "^medident-backup-(\d{8}-\d{6})\.7z$") {
        return [DateTime]::ParseExact($Matches[1], "yyyyMMdd-HHmmss", [System.Globalization.CultureInfo]::InvariantCulture)
    }
    return $null
}

function Get-RetentionKeepSet {
    param(
        [System.IO.FileInfo[]]$Archives,
        [int]$Daily,
        [int]$Weekly,
        [int]$Monthly
    )

    $now = Get-Date
    $keep = [System.Collections.Generic.HashSet[string]]::new()
    $keptWeeks = @{}
    $keptMonths = @{}
    $calendar = [System.Globalization.CultureInfo]::InvariantCulture.Calendar
    $weekRule = [System.Globalization.CalendarWeekRule]::FirstFourDayWeek
    $firstDay = [DayOfWeek]::Monday

    foreach ($archive in ($Archives | Sort-Object Name -Descending)) {
        $backupDate = Get-BackupDateFromArchive -ArchiveName $archive.Name
        if ($null -eq $backupDate) { continue }

        $ageDays = [Math]::Floor(($now - $backupDate).TotalDays)
        if ($ageDays -le $Daily) {
            $keep.Add($archive.BaseName) | Out-Null
            continue
        }

        $week = $calendar.GetWeekOfYear($backupDate, $weekRule, $firstDay)
        $weekKey = "{0}-W{1:D2}" -f $backupDate.Year, $week
        $ageWeeks = [Math]::Floor($ageDays / 7)
        if ($ageWeeks -le $Weekly -and -not $keptWeeks.ContainsKey($weekKey)) {
            $keep.Add($archive.BaseName) | Out-Null
            $keptWeeks[$weekKey] = $true
            continue
        }

        $monthKey = "{0}-{1:D2}" -f $backupDate.Year, $backupDate.Month
        $ageMonths = (($now.Year - $backupDate.Year) * 12) + ($now.Month - $backupDate.Month)
        if ($ageMonths -le $Monthly -and -not $keptMonths.ContainsKey($monthKey)) {
            $keep.Add($archive.BaseName) | Out-Null
            $keptMonths[$monthKey] = $true
        }
    }

    return $keep
}

function Apply-Retention {
    param(
        [string]$RootPath,
        [int]$Daily,
        [int]$Weekly,
        [int]$Monthly
    )

    $archivesDir = Join-Path $RootPath "archives"
    $manifestsDir = Join-Path $RootPath "manifests"

    if (-not (Test-Path $archivesDir)) { return }
    $archives = @(Get-ChildItem -Path $archivesDir -File -Filter "medident-backup-*.7z")
    if ($archives.Count -eq 0) { return }

    $keepSet = Get-RetentionKeepSet -Archives $archives -Daily $Daily -Weekly $Weekly -Monthly $Monthly

    foreach ($archive in $archives) {
        if ($keepSet.Contains($archive.BaseName)) { continue }
        $shaPath = Join-Path $archivesDir ("{0}.sha256" -f $archive.BaseName)
        $manifestPath = Join-Path $manifestsDir ("{0}.manifest.json" -f $archive.BaseName)

        Write-Log -Level "INFO" -Message "Retencion elimina backup antiguo: $($archive.Name)"
        Remove-Item -Path $archive.FullName -Force -ErrorAction SilentlyContinue
        Remove-Item -Path $shaPath -Force -ErrorAction SilentlyContinue
        Remove-Item -Path $manifestPath -Force -ErrorAction SilentlyContinue
    }
}

function Publish-ToCloudRclone {
    param(
        [string]$RcloneRemote,
        [string]$ArchivePathLocal,
        [string]$ShaPathLocal,
        [string]$ManifestPathLocal,
        [string]$LogPathLocal
    )

    if ([string]::IsNullOrWhiteSpace($RcloneRemote)) {
        throw "cloudCopy.rcloneRemote no definido."
    }

    $rcloneCmd = Get-Command rclone -ErrorAction SilentlyContinue
    $rcloneExe = $null
    if ($null -ne $rcloneCmd) {
        $rcloneExe = $rcloneCmd.Source
    } else {
        $candidate = Get-ChildItem -Path "$env:LOCALAPPDATA\Microsoft\WinGet\Packages" -Recurse -File -Filter "rclone.exe" -ErrorAction SilentlyContinue | Select-Object -First 1
        if ($null -eq $candidate) {
            throw "No se encontro rclone en PATH ni en WinGet Packages."
        }
        $rcloneExe = $candidate.FullName
    }
    $archiveName = Split-Path -Leaf $ArchivePathLocal
    $shaName = Split-Path -Leaf $ShaPathLocal
    $manifestName = Split-Path -Leaf $ManifestPathLocal
    $logName = Split-Path -Leaf $LogPathLocal

    $remoteArchives = ($RcloneRemote.TrimEnd("/") + "/archives")
    $remoteManifests = ($RcloneRemote.TrimEnd("/") + "/manifests")
    $remoteLogs = ($RcloneRemote.TrimEnd("/") + "/logs")

    & $rcloneExe @("copyto", $ArchivePathLocal, ($remoteArchives.TrimEnd("/") + "/" + $archiveName), "--checkers=4", "--transfers=2")
    if ($LASTEXITCODE -ne 0) { throw "rclone copyto archivo backup fallo con codigo $LASTEXITCODE" }

    & $rcloneExe @("copyto", $ShaPathLocal, ($remoteArchives.TrimEnd("/") + "/" + $shaName), "--checkers=4", "--transfers=2")
    if ($LASTEXITCODE -ne 0) { throw "rclone copyto checksum fallo con codigo $LASTEXITCODE" }

    & $rcloneExe @("copyto", $ManifestPathLocal, ($remoteManifests.TrimEnd("/") + "/" + $manifestName), "--checkers=4", "--transfers=2")
    if ($LASTEXITCODE -ne 0) { throw "rclone copyto manifest fallo con codigo $LASTEXITCODE" }

    & $rcloneExe @("copyto", $LogPathLocal, ($remoteLogs.TrimEnd("/") + "/" + $logName), "--checkers=4", "--transfers=2")
    if ($LASTEXITCODE -ne 0) { throw "rclone copyto log fallo con codigo $LASTEXITCODE" }
}

$script:Config = Get-Content -Path $ConfigPath -Raw -Encoding UTF8 | ConvertFrom-Json
$storageOnly = $false
if ($null -ne $script:Config.storageOnly) {
    $storageOnly = [bool]$script:Config.storageOnly
}
if ($ForceFullBackup) {
    $storageOnly = $false
}
$cloudEnabled = $false
$cloudProvider = ""
$cloudRemote = ""
if ($null -ne $script:Config.cloudCopy) {
    $cloudEnabled = [bool]$script:Config.cloudCopy.enabled
    $cloudProvider = [string]$script:Config.cloudCopy.provider
    $cloudRemote = [string]$script:Config.cloudCopy.rcloneRemote
}

$localRoot = $script:Config.backupRootLocal
$oneDriveRoot = ""
if ($null -ne $script:Config.PSObject.Properties["backupRootOneDrive"]) {
    $oneDriveRoot = [string]$script:Config.backupRootOneDrive
}
$mirrorToOneDrive = -not [string]::IsNullOrWhiteSpace($oneDriveRoot)
$timestamp = Get-Date -Format "yyyyMMdd-HHmmss"
$backupName = "medident-backup-$timestamp"
$runRoot = Join-Path $localRoot (Join-Path "runs" $backupName)
$dbDir = Join-Path $runRoot "database"
$supabaseDir = Join-Path $runRoot "supabase-storage"
$metaDir = Join-Path $runRoot "meta"
$localArchivesDir = Join-Path $localRoot "archives"
$localManifestsDir = Join-Path $localRoot "manifests"
$localLogsDir = Join-Path $localRoot "logs"
$oneDriveArchivesDir = $null
$oneDriveManifestsDir = $null
$oneDriveLogsDir = $null
if ($mirrorToOneDrive) {
    $oneDriveArchivesDir = Join-Path $oneDriveRoot "archives"
    $oneDriveManifestsDir = Join-Path $oneDriveRoot "manifests"
    $oneDriveLogsDir = Join-Path $oneDriveRoot "logs"
}

foreach ($dir in @(
    $localRoot, $runRoot, $dbDir, $supabaseDir, $metaDir,
    $localArchivesDir, $localManifestsDir, $localLogsDir
)) {
    New-Item -ItemType Directory -Force -Path $dir | Out-Null
}
if ($mirrorToOneDrive) {
    foreach ($dir in @($oneDriveRoot, $oneDriveArchivesDir, $oneDriveManifestsDir, $oneDriveLogsDir)) {
        New-Item -ItemType Directory -Force -Path $dir | Out-Null
    }
}

$script:LogFilePath = Join-Path $localLogsDir ("{0}.log" -f (Get-Date -Format "yyyy-MM-dd"))
if (-not (Test-Path $script:LogFilePath)) {
    New-Item -ItemType File -Path $script:LogFilePath -Force | Out-Null
}

$startTime = Get-Date
$manifest = [ordered]@{
    backupId = $backupName
    timestamp = $startTime.ToString("o")
    timezone = $script:Config.timezone
    status = "IN_PROGRESS"
    components = [ordered]@{
        postgres = [ordered]@{
            dumpFile = "database/medident.dump"
            bytes = 0
            skipped = $false
        }
        supabaseStorage = [ordered]@{}
    }
    artifact = [ordered]@{}
    durationMs = 0
}

try {
    Write-Log -Level "INFO" -Message "Inicio backup: $backupName"
    if ($ForceFullBackup) {
        Write-Log -Level "INFO" -Message "ForceFullBackup activo: se incluye dump PostgreSQL."
    }
    Disable-ProblematicProxy
    if ($DryRun) {
        Write-Log -Level "WARN" -Message "Ejecucion en modo DryRun (no sube ni cifra)."
    }

    if ($storageOnly) {
        Require-Env -Names @("SUPABASE_URL", "SUPABASE_SERVICE_ROLE_KEY", "BACKUP_ENCRYPTION_PASSWORD")
    } else {
        Require-Env -Names @(
            "DB_URL", "DB_USER", "DB_PASSWORD",
            "SUPABASE_URL", "SUPABASE_SERVICE_ROLE_KEY", "BACKUP_ENCRYPTION_PASSWORD"
        )
    }

    $supabaseUrl = [Environment]::GetEnvironmentVariable("SUPABASE_URL").TrimEnd("/")
    $supabaseServiceRoleKey = [Environment]::GetEnvironmentVariable("SUPABASE_SERVICE_ROLE_KEY")

    $sevenZip = Resolve-ArchiveTool

    if ($storageOnly) {
        $manifest.components.postgres.skipped = $true
        $manifest.components.postgres.reason = "storageOnly=true"
        Write-Log -Level "WARN" -Message "Modo storageOnly activo: se omite dump PostgreSQL."
    } else {
        $dbUrl = [Environment]::GetEnvironmentVariable("BACKUP_DB_URL")
        if ([string]::IsNullOrWhiteSpace($dbUrl)) { $dbUrl = [Environment]::GetEnvironmentVariable("DB_URL") }
        $dbUser = [Environment]::GetEnvironmentVariable("BACKUP_DB_USER")
        if ([string]::IsNullOrWhiteSpace($dbUser)) { $dbUser = [Environment]::GetEnvironmentVariable("DB_USER") }
        $dbPassword = [Environment]::GetEnvironmentVariable("BACKUP_DB_PASSWORD")
        if ([string]::IsNullOrWhiteSpace($dbPassword)) { $dbPassword = [Environment]::GetEnvironmentVariable("DB_PASSWORD") }
        $jdbc = Parse-JdbcUrl -JdbcUrl $dbUrl
        $pgDumpExe = Resolve-DbTool -ToolName "pg_dump"

        $dbDumpPath = Join-Path $dbDir "medident.dump"
        Write-Log -Level "INFO" -Message "Generando dump PostgreSQL..."
        $env:PGPASSWORD = $dbPassword
        if ($jdbc.Query.ContainsKey("sslmode")) {
            $env:PGSSLMODE = $jdbc.Query["sslmode"]
        }

        & $pgDumpExe @(
            "--host", $jdbc.Host,
            "--port", $jdbc.Port,
            "--username", $dbUser,
            "--dbname", $jdbc.Database,
            "--format", "custom",
            "--lock-wait-timeout=30s",
            "--no-owner",
            "--no-privileges",
            "--file", $dbDumpPath
        )
        if ($LASTEXITCODE -ne 0) {
            throw "pg_dump fallo con codigo $LASTEXITCODE"
        }
        Remove-Item Env:PGPASSWORD -ErrorAction SilentlyContinue
        Remove-Item Env:PGSSLMODE -ErrorAction SilentlyContinue

        $manifest.components.postgres.bytes = (Get-Item $dbDumpPath).Length
        Write-Log -Level "INFO" -Message "Dump generado: $dbDumpPath"
    }

    $headers = @{
        apikey = $supabaseServiceRoleKey
        Authorization = "Bearer $supabaseServiceRoleKey"
    }

    foreach ($bucket in $script:Config.supabaseBuckets) {
        $bucketDir = Join-Path $supabaseDir $bucket
        New-Item -ItemType Directory -Force -Path $bucketDir | Out-Null

        Write-Log -Level "INFO" -Message "Exportando bucket Supabase: $bucket"
        $count = Export-SupabaseBucket -BaseUrl $supabaseUrl -Bucket $bucket -BucketOutputDir $bucketDir -Headers $headers

        $manifest.components.supabaseStorage[$bucket] = @{
            files = $count
        }
        Write-Log -Level "INFO" -Message "Bucket exportado: $bucket ($count archivos)"
    }

    $manifestPathInRun = Join-Path $metaDir "backup-manifest.json"
    $manifest | ConvertTo-Json -Depth 10 | Set-Content -Path $manifestPathInRun -Encoding UTF8

    $archivePathLocal = Join-Path $localArchivesDir ("{0}.7z" -f $backupName)
    $shaPathLocal = Join-Path $localArchivesDir ("{0}.sha256" -f $backupName)
    $manifestPathLocal = Join-Path $localManifestsDir ("{0}.manifest.json" -f $backupName)

    if (-not $DryRun) {
        Write-Log -Level "INFO" -Message "Empaquetando y cifrando backup..."
        & $sevenZip @(
            "a", "-t7z", "-mx=7", "-mhe=on",
            ("-p{0}" -f [Environment]::GetEnvironmentVariable("BACKUP_ENCRYPTION_PASSWORD")),
            $archivePathLocal,
            (Join-Path $runRoot "*")
        )
        if ($LASTEXITCODE -ne 0) {
            throw "7z fallo con codigo $LASTEXITCODE"
        }

        $hash = (Get-FileHash -Path $archivePathLocal -Algorithm SHA256).Hash.ToLowerInvariant()
        "{0} *{1}" -f $hash, (Split-Path -Leaf $archivePathLocal) | Set-Content -Path $shaPathLocal -Encoding UTF8

        $manifest.status = "SUCCESS"
        $manifest.artifact = @{
            archiveLocal = $archivePathLocal
            sha256 = $hash
            checksumFileLocal = $shaPathLocal
            oneDriveArchive = if ($mirrorToOneDrive) { (Join-Path $oneDriveArchivesDir (Split-Path -Leaf $archivePathLocal)) } else { $null }
        }
        $manifest.durationMs = [int]((Get-Date) - $startTime).TotalMilliseconds
        $manifest | ConvertTo-Json -Depth 10 | Set-Content -Path $manifestPathLocal -Encoding UTF8

        if ($mirrorToOneDrive) {
            Copy-Item -Path $archivePathLocal -Destination $oneDriveArchivesDir -Force
            Copy-Item -Path $shaPathLocal -Destination $oneDriveArchivesDir -Force
            Copy-Item -Path $manifestPathLocal -Destination $oneDriveManifestsDir -Force
            Copy-Item -Path $script:LogFilePath -Destination $oneDriveLogsDir -Force
        }

        if ($cloudEnabled -and $cloudProvider -eq "onedrive-rclone") {
            Write-Log -Level "INFO" -Message "Publicando backup a nube via rclone..."
            Publish-ToCloudRclone `
                -RcloneRemote $cloudRemote `
                -ArchivePathLocal $archivePathLocal `
                -ShaPathLocal $shaPathLocal `
                -ManifestPathLocal $manifestPathLocal `
                -LogPathLocal $script:LogFilePath
            Write-Log -Level "INFO" -Message "Publicacion nube completada: $cloudRemote"
        }
    } else {
        $manifest.status = "DRY_RUN"
        $manifest.durationMs = [int]((Get-Date) - $startTime).TotalMilliseconds
        $manifest | ConvertTo-Json -Depth 10 | Set-Content -Path $manifestPathLocal -Encoding UTF8
    }

    Apply-Retention -RootPath $localRoot -Daily $script:Config.retention.daily -Weekly $script:Config.retention.weekly -Monthly $script:Config.retention.monthly
    if (-not $DryRun -and $mirrorToOneDrive) {
        Apply-Retention -RootPath $oneDriveRoot -Daily $script:Config.retention.daily -Weekly $script:Config.retention.weekly -Monthly $script:Config.retention.monthly
    }

    Remove-Item -Path $runRoot -Recurse -Force -ErrorAction SilentlyContinue
    Write-Log -Level "INFO" -Message "Backup completado correctamente: $backupName"
    exit 0
}
catch {
    $manifest.status = "FAILED"
    $manifest.error = $_.Exception.Message
    $manifest.durationMs = [int]((Get-Date) - $startTime).TotalMilliseconds
    $failedManifestPath = Join-Path $localManifestsDir ("{0}.manifest.json" -f $backupName)
    $manifest | ConvertTo-Json -Depth 10 | Set-Content -Path $failedManifestPath -Encoding UTF8
    Write-Log -Level "ERROR" -Message ("Backup fallo: {0}" -f $_.Exception.Message)
    exit 2
}
