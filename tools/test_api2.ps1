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

$login = GetJson 'POST' '/api/auth/login' @{ username='admin'; password='123456' } $null
$token = ($login | ConvertFrom-Json).data.token

Log "=== 1. 生成合同 (order 1) ==="
Log (GetJson 'POST' '/api/contract/generate/1' $null $token)

Log "=== 2. 订单状态: 待确认 -> 已确认 ==="
Log (GetJson 'PUT' '/api/order/1/status/%E5%B7%B2%E7%A1%AE%E8%AE%A4' $null $token)

Log "=== 3. 订单状态: 已确认 -> 进行中 ==="
Log (GetJson 'PUT' '/api/order/1/status/%E8%BF%9B%E8%A1%8C%E4%B8%AD' $null $token)

Log "=== 4. 订单状态: 进行中 -> 已完成 (释放车辆) ==="
Log (GetJson 'PUT' '/api/order/1/status/%E5%B7%B2%E5%AE%8C%E6%88%90' $null $token)

Log "=== 5. 发表评价 (car 3) ==="
Log (GetJson 'POST' '/api/review' @{ carId=3; orderId=1; rating=5; content='车辆很新，服务好！' } $token)

Log "=== 6. 车辆评价平均分 (car 3) ==="
Log (GetJson 'GET' '/api/review/avg/3' $null $null)

Log "=== 7. 注册新用户 ==="
Log (GetJson 'POST' '/api/auth/register' @{ username='test01'; password='123456'; nickname='测试用户'; phone='13900000001' } $null)

Log "=== 8. AI 生成合同 (最新订单已完成，无待生成) ==="
Log (GetJson 'POST' '/api/ai/chat' @{ sessionId=$null; message='生成合同' } $token)

$out | Out-File -FilePath (Join-Path $env:TEMP 'api_test_result2.txt') -Encoding utf8
Write-Output "done, lines=$($out.Count)"
