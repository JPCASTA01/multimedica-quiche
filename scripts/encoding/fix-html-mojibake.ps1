$ErrorActionPreference = 'Stop'

$root = Join-Path $PSScriptRoot '..\..\src\main\resources\templates'
$root = [System.IO.Path]::GetFullPath($root)

if (-not (Test-Path -LiteralPath $root)) {
    Write-Error "No existe la ruta de templates: $root"
}

$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
$enc1252 = [System.Text.Encoding]::GetEncoding(1252)
$encUtf8 = [System.Text.Encoding]::UTF8
$markers = @([string][char]0x00C3, [string][char]0x00C2, [string][char]0x00E2, [string][char]0x00F0, [string][char]0xFFFD)
$changed = New-Object System.Collections.Generic.List[string]

Get-ChildItem -LiteralPath $root -Recurse -Filter '*.html' | ForEach-Object {
    $path = $_.FullName
    $content = [System.IO.File]::ReadAllText($path, [System.Text.Encoding]::UTF8)
    $hasMarker = $false

    foreach ($m in $markers) {
        if ($content.Contains($m)) {
            $hasMarker = $true
            break
        }
    }

    if (-not $hasMarker) {
        return
    }

    $fixed = $encUtf8.GetString($enc1252.GetBytes($content))
    if ($fixed -ne $content) {
        [System.IO.File]::WriteAllText($path, $fixed, $utf8NoBom)
        $changed.Add($path)
    }
}

if ($changed.Count -eq 0) {
    Write-Host 'No se aplicaron cambios.'
    exit 0
}

Write-Host 'Archivos corregidos:'
$changed | ForEach-Object { Write-Host " - $_" }
exit 0
