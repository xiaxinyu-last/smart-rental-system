$ErrorActionPreference = 'Stop'
$base = 'http://localhost:8081'
$out = New-Object System.Collections.Generic.List[string]
function Log($s) { $out.Add($s) }

function GetJson($method, $path, $body, $token) {
    $headers = @{}
    if ($token) { $headers['Authorization'] = "Bearer $token" }
    $params = @{ Uri = "$base$path"; Method = $method; Headers = $headers }
    if ($null -ne $body) {
        $params['ContentType'] = 'application/json; charset=utf-8'
        $json = $body | ConvertTo-Json -Compress
        $params['Body'] = [System.Text.Encoding]::UTF8.GetBytes($json)
    }
    try {
        $r = Invoke-WebRequest @params -UseBasicParsing
        return $r.Content
    } catch {
        $resp = $_.Exception.Response
        $sr = New-Object System.IO.StreamReader($resp.GetResponseStream())
        return "HTTP $([int]$resp.StatusCode) $($sr.ReadToEnd())"
    }
}

Log "=== 1. login admin/123456 ==="
$login = GetJson 'POST' '/api/auth/login' @{ username='admin'; password='123456' } $null
Log $login
$token = ($login | ConvertFrom-Json).data.token
Log "token ok: $([bool]$token)"

Log "=== 2. wrong password ==="
Log (GetJson 'POST' '/api/auth/login' @{ username='admin'; password='wrong' } $null)

Log "=== 3. GET /api/car/list ==="
Log (GetJson 'GET' '/api/car/list?onlyAvailable=true' $null $null)

Log "=== 4. GET /api/category/list ==="
Log (GetJson 'GET' '/api/category/list' $null $null)

Log "=== 5. GET /api/store/list ==="
Log (GetJson 'GET' '/api/store/list' $null $null)

Log "=== 6. GET /api/stats/overview (admin) ==="
Log (GetJson 'GET' '/api/stats/overview' $null $token)

Log "=== 7. AI chat: car recommendation ==="
Log (GetJson 'POST' '/api/ai/chat' @{ sessionId=$null; message='有什么车型推荐？' } $token)

Log "=== 8. AI chat: rent order ==="
Log (GetJson 'POST' '/api/ai/chat' @{ sessionId=$null; message='租本田CR-V 3天' } $token)

Log "=== 9. GET /api/order/page (admin) ==="
Log (GetJson 'GET' '/api/order/page?current=1&size=10' $null $token)

Log "=== 10. POST /api/backup ==="
Log (GetJson 'POST' '/api/backup' $null $token)

Log "=== 11. GET /api/backup/list ==="
Log (GetJson 'GET' '/api/backup/list' $null $token)

$out | Out-File -FilePath (Join-Path $env:TEMP 'api_test_result.txt') -Encoding utf8
Write-Output "done, lines=$($out.Count)"
