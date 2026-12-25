$ErrorActionPreference = 'Stop'
$base = 'http://localhost:8081'
$tmpOut = Join-Path $env:TEMP 'role_probe_out.json'
$tmpIn = Join-Path $env:TEMP 'role_probe_in.json'

function Call([string]$method, [string]$path, $body, [string]$token) {
  $a = @('-s', '-X', $method, ($base + $path), '-o', $tmpOut, '-w', '%{http_code}')
  if ($token) { $a += @('-H', "Authorization: Bearer $token") }
  if ($null -ne $body) {
     $json = if ($body -is [string]) { $body } else { $body | ConvertTo-Json -Depth 6 -Compress }
     [System.IO.File]::WriteAllText($tmpIn, $json, (New-Object System.Text.UTF8Encoding($false)))
     $a += @('-H', 'Content-Type: application/json; charset=utf-8', '--data-binary', "@$tmpIn")
  }
  $code = (& curl.exe @a)
  $raw = [System.IO.File]::ReadAllText($tmpOut, [System.Text.Encoding]::UTF8)
  $obj = $null
  try { $obj = $raw | ConvertFrom-Json } catch { }
  return [pscustomobject]@{ http = [int]$code; obj = $obj; raw = $raw }
}

$script:pass = 0
$script:fail = 0
function Check([string]$name, [bool]$cond, [string]$detail) {
  if ($cond) { Write-Output ("PASS | " + $name); $script:pass++ }
  else { Write-Output ("FAIL | " + $name + " | " + $detail); $script:fail++ }
}

# ---- logins ----
$admin = Call 'POST' '/api/auth/login' @{ username='admin'; password='123456' } $null
$adminToken = $admin.obj.data.token
Check '管理员登录' ($admin.obj.code -eq 200 -and $adminToken) $admin.raw

$service = Call 'POST' '/api/auth/login' @{ username='service'; password='123456' } $null
$serviceToken = $service.obj.data.token
Check '客服登录' ($service.obj.code -eq 200 -and $serviceToken) $service.raw

$user = Call 'POST' '/api/auth/login' @{ username='user'; password='123456' } $null
$userToken = $user.obj.data.token
Check '普通用户登录' ($user.obj.code -eq 200 -and $userToken) $user.raw

# ---- contract page filtering ----
$cpAdmin = Call 'GET' '/api/contract/page?current=1&size=50' $null $adminToken
Check '管理员可看全部合同' ($cpAdmin.obj.code -eq 200 -and $cpAdmin.obj.data.total -ge 1) $cpAdmin.raw

$cpUser = Call 'GET' '/api/contract/page?current=1&size=50' $null $userToken
$okUserOnly = $false
if ($cpUser.obj.code -eq 200) {
  $okUserOnly = $true
  foreach ($r in $cpUser.obj.data.records) { if ($r.userId -ne 3) { $okUserOnly = $false } }
}
Check '普通用户只看到自己的合同' ($cpUser.obj.code -eq 200 -and $okUserOnly -and $cpUser.obj.data.total -ge 1) $cpUser.raw

$cpService = Call 'GET' '/api/contract/page?current=1&size=50' $null $serviceToken
Check '客服可看全部合同' ($cpService.obj.code -eq 200 -and $cpService.obj.data.total -ge 1) $cpService.raw

# ---- regenerate contract 1 (fix old content) ----
$regen = Call 'POST' '/api/contract/1/regenerate' $null $adminToken
$regenOk = $false
if ($regen.obj.code -eq 200 -and $regen.obj.data.content) {
  $c = $regen.obj.data.content
  $regenOk = ($c -match '承租方（乙方）：普通用户') -and ($c -match '第一条 租赁车辆') -and ($c -match '第六条 保险与事故处理') -and ($c -notmatch '系统管理员') -and ($c.Length -gt 2000)
}
Check '管理员重新生成合同正文（规范模板、乙方=普通用户）' $regenOk ("code=" + $regen.obj.code + " len=" + $regen.obj.data.content.Length)

$cpUser2 = Call 'GET' '/api/contract/page?current=1&size=50' $null $userToken
$rec0 = $cpUser2.obj.data.records[0]
Check '合同列表带出订单号/承租方/车辆' ($rec0.orderNo -and $rec0.nickname -eq '普通用户' -and $rec0.carName) $cpUser2.raw

# ---- order status gate ----
$g2 = Call 'POST' '/api/contract/generate/2' $null $userToken
Check '待确认订单不能生成合同' ($g2.obj.code -eq 400 -and $g2.obj.message -match '确认') $g2.raw

# ---- role gates ----
$adminGen = Call 'POST' '/api/contract/generate/2' $null $adminToken
Check '管理员不能生成合同(403)' ($adminGen.obj.code -eq 403) $adminGen.raw

$adminOrder = Call 'POST' '/api/order' @{ carId = 9; startDate = '2026-12-25'; endDate = '2026-12-27' } $adminToken
Check '管理员不能通过接口下单(403)' ($adminOrder.obj.code -eq 403) $adminOrder.raw

$adminChat = Call 'POST' '/api/ai/chat' @{ message = '租本田CR-V 3天' } $adminToken
Check '管理员在AI客服下单被拒（提示身份）' ($adminChat.obj.code -eq 200 -and $adminChat.obj.data.reply -match '管理员') $adminChat.raw
$adminChat2 = Call 'POST' '/api/ai/chat' @{ message = '生成合同' } $adminToken
Check '管理员在AI客服生成合同被拒（提示身份）' ($adminChat2.obj.code -eq 200 -and $adminChat2.obj.data.reply -match '管理员') $adminChat2.raw

$serviceCar = Call 'POST' '/api/car' @{ name = 'probe'; categoryId = 1; dailyPrice = 1 } $serviceToken
Check '客服不能新增车辆(仅管理员, 403)' ($serviceCar.obj.code -eq 403) $serviceCar.raw

$serviceReview = Call 'POST' '/api/review' @{ carId = 3; rating = 5; content = 'probe' } $serviceToken
Check '客服不能发表评价(仅用户, 403)' ($serviceReview.obj.code -eq 403) $serviceReview.raw

$adminGetOrder = Call 'GET' '/api/order/1' $null $adminToken
Check '管理员可查看任意订单' ($adminGetOrder.obj.code -eq 200) $adminGetOrder.raw

$userGetOrder = Call 'GET' '/api/order/1' $null $userToken
Check '用户可查看自己的订单' ($userGetOrder.obj.code -eq 200) $userGetOrder.raw

# ---- another user cannot see order 1 / contract 1 ----
$suffix = Get-Random -Minimum 1000 -Maximum 9999
$uname = "roleprobe$suffix"
$reg = Call 'POST' '/api/auth/register' @{ username = $uname; password = '123456'; nickname = '权限探针'; phone = '13900009999' } $null
$lu = Call 'POST' '/api/auth/login' @{ username = $uname; password = '123456' } $null
$u2Token = $lu.obj.data.token
Check '注册新用户成功' ($reg.obj.code -eq 200 -and $u2Token) $lu.raw

$o2 = Call 'GET' '/api/order/1' $null $u2Token
Check '新用户不能查看他人订单(403)' ($o2.obj.code -eq 403) $o2.raw

$c2 = Call 'POST' '/api/contract/generate/1' $null $u2Token
Check '新用户不能为他人订单生成合同(403)' ($c2.obj.code -eq 403) $c2.raw

$cp2 = Call 'GET' '/api/contract/page?current=1&size=50' $null $u2Token
Check '新用户合同列表为空（看不到他人合同）' ($cp2.obj.code -eq 200 -and $cp2.obj.data.total -eq 0) $cp2.raw

$adminSessions = Call 'GET' '/api/ai/sessions' $null $adminToken
if ($adminSessions.obj.code -eq 200 -and $adminSessions.obj.data.Count -gt 0) {
  $sid = $adminSessions.obj.data[0].id
  $m2 = Call 'GET' ("/api/ai/messages/" + $sid) $null $u2Token
  Check '新用户不能查看他人AI会话消息(403)' ($m2.obj.code -eq 403) $m2.raw
} else {
  Check '管理员有AI会话可供越权测试' $false 'no sessions'
}

$pub = Call 'GET' '/api/car/list' $null $null
Check '车辆列表公开可访问' ($pub.obj.code -eq 200) $pub.raw

Write-Output ("==== RESULT pass=" + $script:pass + " fail=" + $script:fail)
