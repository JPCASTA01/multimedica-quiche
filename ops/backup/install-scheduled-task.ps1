[CmdletBinding()]
param(
    [string]$ConfigPath = "",
    [string]$TaskName = "MultimedicaQuiche-Backup-Semanal",
    [string]$RunAsUser = "$env:USERDOMAIN\$env:USERNAME",
    [ValidateSet("Highest", "Limited")]
    [string]$RunLevel = "Limited"
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

if ([string]::IsNullOrWhiteSpace($ConfigPath)) {
    $scriptRoot = if (-not [string]::IsNullOrWhiteSpace($PSScriptRoot)) { $PSScriptRoot } else { Split-Path -Parent $MyInvocation.MyCommand.Path }
    $ConfigPath = Join-Path $scriptRoot "backup.config.json"
}

if (-not (Test-Path $ConfigPath)) {
    throw "No existe archivo de configuracion: $ConfigPath"
}

$config = Get-Content -Path $ConfigPath -Raw -Encoding UTF8 | ConvertFrom-Json
if ([string]::IsNullOrWhiteSpace($config.scheduleTime)) {
    throw "scheduleTime no definido en $ConfigPath"
}
$scheduleDayOfWeek = [string]$config.scheduleDayOfWeek
if ([string]::IsNullOrWhiteSpace($scheduleDayOfWeek)) {
    $scheduleDayOfWeek = "Saturday"
}

$start = [DateTime]::ParseExact($config.scheduleTime, "HH:mm", [System.Globalization.CultureInfo]::InvariantCulture)
$timeString = $start.ToString("HH:mm")
$backupScript = Join-Path $PSScriptRoot "backup.ps1"

$actionArgs = @(
    "-NoProfile",
    "-ExecutionPolicy", "Bypass",
    "-File", ('"{0}"' -f $backupScript),
    "-ConfigPath", ('"{0}"' -f $ConfigPath)
) -join " "

$action = New-ScheduledTaskAction -Execute "powershell.exe" -Argument $actionArgs
$trigger = New-ScheduledTaskTrigger -Weekly -WeeksInterval 1 -DaysOfWeek $scheduleDayOfWeek -At $timeString
$settings = New-ScheduledTaskSettingsSet `
    -AllowStartIfOnBatteries `
    -DontStopIfGoingOnBatteries `
    -StartWhenAvailable `
    -RestartCount 3 `
    -RestartInterval (New-TimeSpan -Minutes 15)

# S4U: intenta ejecutar aunque no haya sesion interactiva.
$principal = New-ScheduledTaskPrincipal -UserId $RunAsUser -LogonType S4U -RunLevel $RunLevel

Register-ScheduledTask `
    -TaskName $TaskName `
    -Action $action `
    -Trigger $trigger `
    -Settings $settings `
    -Principal $principal `
    -Force | Out-Null

Write-Host "Tarea programada instalada: $TaskName"
Write-Host "Horario semanal: $scheduleDayOfWeek $timeString (config.timezone=$($config.timezone))"
Write-Host "Usuario: $RunAsUser"
Write-Host "Nota: verificar que OneDrive sincroniza en este perfil para evitar respaldos pendientes de subida."
