#requires -Version 7.0
<#
Read-only GET probe. No credentials, cookies, redirects, bodies or unfiltered headers are saved.
Does NOT emulate browser caching and does NOT measure authenticated clinical responses.
#>
[CmdletBinding()]
param(
    [Parameter(Mandatory)][uri]$BaseUrl,
    [string]$Version = ''
)
$ErrorActionPreference = 'Stop'
if (($BaseUrl.Scheme -ne 'https' -and -not ($BaseUrl.Scheme -eq 'http' -and $BaseUrl.IsLoopback)) -or
    $BaseUrl.UserInfo -or $BaseUrl.Query -or $BaseUrl.Fragment) {
    throw 'Use an HTTPS public base URL (or local HTTP), without credentials, query or fragment.'
}
$handler = [System.Net.Http.HttpClientHandler]::new()
$handler.UseCookies = $false
$handler.AllowAutoRedirect = $false
$handler.AutomaticDecompression = [System.Net.DecompressionMethods]::None
$client = [System.Net.Http.HttpClient]::new($handler)
$assets = @('css/app.css', 'js/app.js', 'img/Logo-Icono.webp',
    'img/logo-multimedica-index.webp', 'img/logo-multimedica-quiche.webp')
try {
    foreach ($asset in $assets) {
        $identityHash = $null
        foreach ($encoding in @('identity', 'gzip', 'br')) {
            $uriText = $BaseUrl.AbsoluteUri.TrimEnd('/') + '/' + $asset
            if ($Version) { $uriText += '?v=' + [uri]::EscapeDataString($Version) }
            $request = [System.Net.Http.HttpRequestMessage]::new([System.Net.Http.HttpMethod]::Get, $uriText)
            $null = $request.Headers.TryAddWithoutValidation('Accept-Encoding', $encoding)
            $cancel = [System.Threading.CancellationTokenSource]::new([TimeSpan]::FromSeconds(30))
            $response = $null
            $raw = [System.IO.MemoryStream]::new()
            $watch = [System.Diagnostics.Stopwatch]::StartNew()
            try {
                $response = $client.SendAsync($request, [System.Net.Http.HttpCompletionOption]::ResponseHeadersRead,
                    $cancel.Token).GetAwaiter().GetResult()
                $stream = $response.Content.ReadAsStreamAsync($cancel.Token).GetAwaiter().GetResult()
                try {
                    $buffer = [byte[]]::new(16384)
                    while (($read = $stream.ReadAsync($buffer, 0, $buffer.Length, $cancel.Token).GetAwaiter().GetResult()) -gt 0) {
                        if ($raw.Length + $read -gt 8388608) { throw 'Response exceeds 8 MiB safety limit.' }
                        $raw.Write($buffer, 0, $read)
                    }
                } finally { $stream.Dispose() }
                $watch.Stop()
                $actualEncoding = ($response.Content.Headers.ContentEncoding -join ',')
                $decoded = $null
                $decoder = $null
                $raw.Position = 0
                try {
                    if ($actualEncoding -eq 'gzip') {
                        $decoder = [System.IO.Compression.GZipStream]::new($raw, [System.IO.Compression.CompressionMode]::Decompress, $true)
                    } elseif ($actualEncoding -eq 'br') {
                        $decoder = [System.IO.Compression.BrotliStream]::new($raw, [System.IO.Compression.CompressionMode]::Decompress, $true)
                    } elseif ($actualEncoding) { throw 'Unexpected content encoding.' }
                    $decoded = [System.IO.MemoryStream]::new()
                    $source = if ($decoder) { $decoder } else { $raw }
                    $buffer = [byte[]]::new(16384)
                    while (($read = $source.Read($buffer, 0, $buffer.Length)) -gt 0) {
                        if ($decoded.Length + $read -gt 16777216) { throw 'Decoded response exceeds 16 MiB safety limit.' }
                        $decoded.Write($buffer, 0, $read)
                    }
                    $hash = [Convert]::ToHexString([System.Security.Cryptography.SHA256]::HashData($decoded.ToArray()))
                    if ($encoding -eq 'identity' -and [int]$response.StatusCode -eq 200) { $identityHash = $hash }
                    [pscustomobject]@{
                        asset = $asset
                        requested_encoding = $encoding
                        status = [int]$response.StatusCode
                        content_encoding = $actualEncoding
                        content_type = [string]$response.Content.Headers.ContentType
                        cache_control = [string]$response.Headers.CacheControl
                        vary = ($response.Headers.Vary -join ',')
                        etag = [string]$response.Headers.ETag
                        last_modified = [string]$response.Content.Headers.LastModified
                        transfer_body_bytes = $raw.Length
                        decoded_bytes = $decoded.Length
                        duration_ms = $watch.ElapsedMilliseconds
                        same_as_identity = ($null -ne $identityHash -and $identityHash -eq $hash -and [int]$response.StatusCode -eq 200)
                    }
                } finally {
                    if ($decoder) { $decoder.Dispose() }
                    if ($decoded) { $decoded.Dispose() }
                }
            } finally {
                $raw.Dispose()
                if ($response) { $response.Dispose() }
                $request.Dispose()
                $cancel.Dispose()
            }
        }
    }
} finally { $client.Dispose(); $handler.Dispose() }
