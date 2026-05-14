$ErrorActionPreference = 'Stop'

$root = Join-Path $PSScriptRoot '..\..\src\main\resources\templates'
$root = [System.IO.Path]::GetFullPath($root)

if (-not (Test-Path -LiteralPath $root)) {
    Write-Error "No existe la ruta de templates: $root"
}

$markers = @([string][char]0x00C3, [string][char]0x00C2, [string][char]0x00E2, [string][char]0x00F0, [string][char]0xFFFD)
$hits = New-Object System.Collections.Generic.List[string]

Get-ChildItem -LiteralPath $root -Recurse -Filter '*.html' | ForEach-Object {
    $path = $_.FullName
    $content = [System.IO.File]::ReadAllText($path, [System.Text.Encoding]::UTF8)

    foreach ($m in $markers) {
        if ($content.Contains($m)) {
            $hits.Add("$path -> contiene marcador '$m'")
            break
        }
    }
}

if ($hits.Count -gt 0) {
    Write-Host 'Se detectaron posibles problemas de codificacion en HTML:'
    $hits | ForEach-Object { Write-Host " - $_" }
    exit 1
}

Write-Host 'OK: No se detecto mojibake en archivos HTML.'
exit 0
