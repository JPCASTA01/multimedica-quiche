[CmdletBinding()]
param(
    [string]$RemoteName = "onedrive-medident",
    [string]$RemotePath = "Multimedica Quiche/backups"
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

function Ensure-Command {
    param([string]$Name)
    $cmd = Get-Command $Name -ErrorAction SilentlyContinue
    return $cmd
}

function Find-RcloneExecutable {
    $cmd = Ensure-Command -Name "rclone"
    if ($null -ne $cmd) { return $cmd.Source }
    $candidate = Get-ChildItem -Path "$env:LOCALAPPDATA\Microsoft\WinGet\Packages" -Recurse -File -Filter "rclone.exe" -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($null -ne $candidate) { return $candidate.FullName }
    return $null
}

$rcloneExe = Find-RcloneExecutable
if ([string]::IsNullOrWhiteSpace($rcloneExe)) {
    Write-Host "rclone no encontrado. Intentando instalar con winget..."
    $winget = Ensure-Command -Name "winget"
    if ($null -eq $winget) {
        throw "No se encontro winget. Instala rclone manualmente y vuelve a ejecutar este script."
    }

    winget install --id Rclone.Rclone --exact --silent --accept-package-agreements --accept-source-agreements
    $rcloneExe = Find-RcloneExecutable
    if ([string]::IsNullOrWhiteSpace($rcloneExe)) {
        throw "No se pudo instalar rclone automaticamente. Instala rclone y reintenta."
    }
}

Write-Host "rclone detectado en: $rcloneExe"
Write-Host ""
Write-Host "Paso 1 - Configuracion OAuth de OneDrive (interactivo)"
Write-Host "Ejecuta ahora este comando y sigue el asistente:"
Write-Host "  rclone config"
Write-Host ""
Write-Host "En el asistente usa:"
Write-Host "  - New remote name: $RemoteName"
Write-Host "  - Storage: onedrive"
Write-Host "  - client_id/client_secret: dejar vacio (o tus valores Azure si tienes)"
Write-Host "  - region: global"
Write-Host "  - auto config: yes (abrira navegador para autorizar)"
Write-Host ""
Write-Host "Paso 2 - Validar conexion del remote"
Write-Host ("  rclone lsd {0}:" -f $RemoteName)
Write-Host ""
Write-Host "Paso 3 - Crear carpeta destino remota (si no existe)"
Write-Host ("  rclone mkdir `"{0}:{1}/archives`"" -f $RemoteName, $RemotePath)
Write-Host ("  rclone mkdir `"{0}:{1}/manifests`"" -f $RemoteName, $RemotePath)
Write-Host ("  rclone mkdir `"{0}:{1}/logs`"" -f $RemoteName, $RemotePath)
Write-Host ""
Write-Host "Paso 4 - Activar cloudCopy en backup.config.json"
Write-Host "  cloudCopy.enabled = true"
Write-Host "  cloudCopy.provider = onedrive-rclone"
Write-Host ("  cloudCopy.rcloneRemote = {0}:{1}" -f $RemoteName, $RemotePath)
Write-Host ""
Write-Host "Paso 5 - Prueba rapida de subida"
Write-Host ("  rclone about {0}:" -f $RemoteName)
Write-Host ""
Write-Host "Listo: despues de esto backup.ps1 podra subir directo por internet a OneDrive."
