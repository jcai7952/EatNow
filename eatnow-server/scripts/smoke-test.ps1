# EatNow 后端冒烟测试（PowerShell 5.1+）
# 用法：后端启动后执行  powershell -ExecutionPolicy Bypass -File eatnow-server/scripts/smoke-test.ps1
# 覆盖：登录 → 菜单 → 堂食下单/支付/接单/出餐/完成/清台 → 外卖校验 → 自取取餐号 → 库存校验 → 报表
param([string]$Base = "http://localhost:8080")

$ErrorActionPreference = "Stop"
[Console]::OutputEncoding = [System.Text.Encoding]::UTF8
$script:pass = 0; $script:fail = 0

function Invoke-Api($Method, $Path, $Body = $null, $Token = $null) {
    $headers = @{}
    if ($Token) { $headers["Authorization"] = $Token }
    $params = @{ Method = $Method; Uri = "$Base$Path"; Headers = $headers; ContentType = "application/json; charset=utf-8" }
    if ($null -ne $Body) {
        $json = $Body | ConvertTo-Json -Depth 10 -Compress
        $params["Body"] = [System.Text.Encoding]::UTF8.GetBytes($json)
    }
    try {
        # PS 5.1 的 Invoke-RestMethod 会按 ISO-8859-1 解码无 charset 的 JSON，这里手动按 UTF-8 解码
        $resp = Invoke-WebRequest @params -UseBasicParsing
        $text = [System.Text.Encoding]::UTF8.GetString($resp.RawContentStream.ToArray())
        return $text | ConvertFrom-Json
    } catch { return @{ code = -1; msg = $_.Exception.Message } }
}
function Assert-True($cond, $name) {
    if ($cond) { $script:pass++; Write-Host "  [PASS] $name" -ForegroundColor Green }
    else { $script:fail++; Write-Host "  [FAIL] $name" -ForegroundColor Red }
}
function Assert-Ok($res, $name) { Assert-True ($res.code -eq 0) "$name  (code=$($res.code) msg=$($res.msg))" }
function Assert-Fail($res, $name) { Assert-True ($res.code -ne 0) "$name  (code=$($res.code) msg=$($res.msg))" }

Write-Host "== 1. 登录 =="
$admin = Invoke-Api POST "/api/auth/admin-login" @{ username = "admin"; password = "admin123" }
Assert-Ok $admin "管理员登录"; $AT = $admin.data.token
$staff = Invoke-Api POST "/api/auth/admin-login" @{ username = "staff"; password = "admin123" }
Assert-Ok $staff "员工登录"; $ST = $staff.data.token
$user = Invoke-Api POST "/api/auth/login-phone" @{ phone = "13800000001"; code = "123456" }
Assert-Ok $user "顾客手机号登录"; $UT = $user.data.token
$wx = Invoke-Api POST "/api/auth/wx-login" @{ code = "smoke-code-001"; nickname = "冒烟测试" }
Assert-Ok $wx "顾客微信 mock 登录"
Assert-True ((Invoke-Api GET "/api/admin/profile").code -eq 401) "无 token 访问管理接口 → 401"
Assert-True ((Invoke-Api GET "/api/admin/employee/page" $null $ST).code -eq 403) "STAFF 访问员工接口 → 403"

Write-Host "== 2. 门店 / 菜单 / 桌台 =="
$shop = Invoke-Api GET "/api/app/shop/config"
Assert-Ok $shop "门店配置"; $packing = [decimal]$shop.data.packingFee; $delivery = [decimal]$shop.data.deliveryFee; $minDelivery = [decimal]$shop.data.minDeliveryAmount
$menu = Invoke-Api GET "/api/app/menu"
Assert-Ok $menu "完整菜单"
Assert-True ($menu.data.Count -ge 7) "菜单分类数 >= 7 (实际 $($menu.data.Count))"
$allItems = @(); foreach ($c in $menu.data) { $allItems += $c.items }
$dishA = $allItems | Where-Object { $_.kind -eq "dish" -and $_.name -eq "招牌红烧肉" } | Select-Object -First 1
$rice  = $allItems | Where-Object { $_.kind -eq "dish" -and $_.name -eq "米饭" } | Select-Object -First 1
$wings = $allItems | Where-Object { $_.kind -eq "dish" -and $_.name -eq "蒜香鸡翅" } | Select-Object -First 1
$setmeal = $allItems | Where-Object { $_.kind -eq "setmeal" } | Select-Object -First 1
$spicy = $allItems | Where-Object { $_.kind -eq "dish" -and $_.flavors.Count -gt 0 } | Select-Object -First 1
Assert-True ($null -ne $dishA -and $null -ne $rice -and $null -ne $setmeal) "菜单包含 招牌红烧肉/米饭/套餐"
Assert-True ($spicy.flavors[0].value.Count -gt 0) "口味 JSON 正确解析 ($($spicy.name): $($spicy.flavors[0].name))"
$tables = Invoke-Api GET "/api/admin/table/list" $null $AT
Assert-Ok $tables "桌台列表"
$tableA01 = $tables.data | Where-Object { $_.tableNo -eq "A01" }
$tableA03 = $tables.data | Where-Object { $_.tableNo -eq "A03" }
Assert-True ($tableA03.activeOrders -ge 1) "A03 进行中订单数 >= 1（种子）"
$byNo = Invoke-Api GET "/api/app/table/by-no/a01"
Assert-Ok $byNo "按桌号查询 a01 → A01"

Write-Host "== 3. 堂食：下单 → 支付 → 接单 → 出餐 → 完成 → 清台 =="
$statsBefore = (Invoke-Api GET "/api/admin/order/stats" $null $AT).data
$submit = Invoke-Api POST "/api/app/order/submit" @{
    orderType = 1; tableId = $tableA01.id; tablewareNumber = 2; remark = "冒烟测试-堂食"
    items = @(@{ dishId = $dishA.id; number = 1 }, @{ dishId = $rice.id; number = 2 }, @{ dishId = $spicy.id; number = 1; flavor = $spicy.flavors[0].value[0] })
} $UT
Assert-Ok $submit "堂食下单"
$expected = [decimal]$dishA.price + 2 * [decimal]$rice.price + [decimal]$spicy.price
Assert-True ([decimal]$submit.data.totalAmount -eq $expected) "堂食金额服务端重算 = $expected (实际 $($submit.data.totalAmount))"
$oid = $submit.data.orderId
$detail = Invoke-Api GET "/api/app/order/$oid" $null $UT
Assert-True ($detail.data.status -eq 1 -and $detail.data.payDeadline) "下单后状态=待支付且有 payDeadline"
Assert-Fail (Invoke-Api POST "/api/admin/order/$oid/accept" $null $AT) "未支付订单不能接单"
$pay = Invoke-Api POST "/api/app/order/$oid/pay" @{ payMethod = "mock" } $UT
Assert-Ok $pay "模拟支付"
Assert-True ($pay.data.pickupCode -match '^\d{3}$') "分配取餐号 $($pay.data.pickupCode)"
$pay2 = Invoke-Api POST "/api/app/order/$oid/pay" @{ payMethod = "mock" } $UT
Assert-True ($pay2.code -eq 0 -and $pay2.data.pickupCode -eq $pay.data.pickupCode) "重复支付幂等"
$tA01 = (Invoke-Api GET "/api/admin/table/list" $null $AT).data | Where-Object { $_.tableNo -eq "A01" }
Assert-True ($tA01.status -eq 1) "支付后 A01 → 使用中"
$statsAfter = (Invoke-Api GET "/api/admin/order/stats" $null $AT).data
Assert-True ($statsAfter.toBeAccepted -eq $statsBefore.toBeAccepted + 1) "stats 待接单 +1"
$kitchen = Invoke-Api GET "/api/admin/order/kitchen" $null $AT
Assert-True (@($kitchen.data | Where-Object { $_.id -eq $oid }).Count -eq 1) "后厨看板包含新订单"
Assert-Fail (Invoke-Api POST "/api/admin/order/$oid/ready" $null $AT) "待接单不能直接出餐"
Assert-Ok (Invoke-Api POST "/api/admin/order/$oid/accept" $null $AT) "接单"
Assert-Fail (Invoke-Api POST "/api/app/order/$oid/cancel" @{ reason = "test" } $UT) "制作中顾客不能取消"
Assert-Ok (Invoke-Api POST "/api/admin/order/$oid/ready" $null $AT) "出餐"
$d2 = (Invoke-Api GET "/api/app/order/$oid" $null $UT).data
Assert-True ($d2.status -eq 4 -and $d2.statusLabel -eq "已上菜") "堂食状态4文案=已上菜 (实际 $($d2.statusLabel))"
Assert-Ok (Invoke-Api POST "/api/admin/order/$oid/complete" $null $AT) "完成"
$tA01 = (Invoke-Api GET "/api/admin/table/list" $null $AT).data | Where-Object { $_.tableNo -eq "A01" }
Assert-True ($tA01.status -eq 2 -or $tA01.activeOrders -gt 0) "完成后 A01 → 待清理（无其他进行中订单）(status=$($tA01.status) active=$($tA01.activeOrders))"
if ($tA01.activeOrders -eq 0) {
    Assert-Ok (Invoke-Api POST "/api/admin/table/$($tableA01.id)/clear" $null $AT) "清台"
    $tA01 = (Invoke-Api GET "/api/admin/table/list" $null $AT).data | Where-Object { $_.tableNo -eq "A01" }
    Assert-True ($tA01.status -eq 0) "清台后 A01 → 空闲"
}
Assert-Fail (Invoke-Api POST "/api/admin/table/$($tableA03.id)/clear" $null $AT) "A03 有进行中订单，清台被拒"

Write-Host "== 4. 外卖 =="
$addr = (Invoke-Api GET "/api/app/address/list" $null $UT).data | Select-Object -First 1
$low = Invoke-Api POST "/api/app/order/submit" @{ orderType = 2; addressId = $addr.id; items = @(@{ dishId = $rice.id; number = 1 }) } $UT
Assert-Fail $low "外卖低于起送价被拒 ($($low.msg))"
$noAddr = Invoke-Api POST "/api/app/order/submit" @{ orderType = 2; items = @(@{ dishId = $dishA.id; number = 1 }) } $UT
Assert-Fail $noAddr "外卖缺地址被拒"
$dlv = Invoke-Api POST "/api/app/order/submit" @{ orderType = 2; addressId = $addr.id; items = @(@{ dishId = $dishA.id; number = 1 }) } $UT
Assert-Ok $dlv "外卖下单"
Assert-True ([decimal]$dlv.data.totalAmount -eq ([decimal]$dishA.price + $packing + $delivery)) "外卖金额 = 商品 + 打包费 + 配送费"
Assert-Ok (Invoke-Api POST "/api/app/order/$($dlv.data.orderId)/pay" @{} $UT) "外卖支付"
Assert-Ok (Invoke-Api POST "/api/app/order/$($dlv.data.orderId)/cancel" @{ reason = "不想要了" } $UT) "待接单顾客取消（退款）"
$dc = (Invoke-Api GET "/api/app/order/$($dlv.data.orderId)" $null $UT).data
Assert-True ($dc.status -eq 6 -and $dc.payStatus -eq 2) "取消后 status=6, payStatus=2 已退款"

Write-Host "== 5. 自取 + 套餐 + 库存 =="
$pk = Invoke-Api POST "/api/app/order/submit" @{ orderType = 3; phone = "13800000001"; items = @(@{ setmealId = $setmeal.id; number = 1 }) } $UT
Assert-Ok $pk "自取下单（套餐）"
Assert-True ([decimal]$pk.data.totalAmount -eq ([decimal]$setmeal.price + $packing)) "自取金额 = 套餐 + 打包费"
$pkPay = Invoke-Api POST "/api/app/order/$($pk.data.orderId)/pay" @{} $UT
Assert-Ok $pkPay "自取支付"
Assert-True ([int]$pkPay.data.pickupCode -gt [int]$pay.data.pickupCode) "取餐号递增 ($($pay.data.pickupCode) → $($pkPay.data.pickupCode))"
$pkd = (Invoke-Api GET "/api/app/order/$($pk.data.orderId)" $null $UT).data
Assert-True ($pkd.statusLabel -eq "待接单") "自取待接单文案"
Assert-Ok (Invoke-Api POST "/api/admin/order/$($pk.data.orderId)/accept" $null $AT) "自取接单"
Assert-Ok (Invoke-Api POST "/api/admin/order/$($pk.data.orderId)/ready" $null $AT) "自取出餐"
Assert-True ((Invoke-Api GET "/api/app/order/$($pk.data.orderId)" $null $UT).data.statusLabel -eq "待取餐") "自取状态4文案=待取餐"
Assert-Ok (Invoke-Api POST "/api/app/order/$($pk.data.orderId)/confirm" $null $UT) "顾客确认取餐 → 已完成"
$stockBefore = $wings.stock
$over = Invoke-Api POST "/api/app/order/submit" @{ orderType = 3; phone = "13800000001"; items = @(@{ dishId = $wings.id; number = ($stockBefore + 1) }) } $UT
Assert-Fail $over "限库存菜品超量被拒 ($($over.msg))"
$one = Invoke-Api POST "/api/app/order/submit" @{ orderType = 3; phone = "13800000001"; items = @(@{ dishId = $wings.id; number = 1 }) } $UT
Assert-Ok $one "限库存菜品下单 1 份（预扣）"
$menu2 = Invoke-Api GET "/api/app/menu"; $w2 = @(); foreach ($c in $menu2.data) { $w2 += $c.items }; $w2 = $w2 | Where-Object { $_.name -eq "蒜香鸡翅" }
Assert-True ($w2.stock -eq $stockBefore - 1) "提交后库存 -1 ($stockBefore → $($w2.stock))"
Assert-Ok (Invoke-Api POST "/api/app/order/$($one.data.orderId)/cancel" @{} $UT) "取消未支付订单"
$menu3 = Invoke-Api GET "/api/app/menu"; $w3 = @(); foreach ($c in $menu3.data) { $w3 += $c.items }; $w3 = $w3 | Where-Object { $_.name -eq "蒜香鸡翅" }
Assert-True ($w3.stock -eq $stockBefore) "取消后库存回补 ($($w3.stock))"

Write-Host "== 6. 管理端查询 / 报表 / 菜单管理 =="
$page = Invoke-Api GET "/api/admin/order/page?pageNum=1&pageSize=5&status=5" $null $AT
Assert-True ($page.code -eq 0 -and $page.data.total -ge 14) "已完成订单分页 total >= 14 (实际 $($page.data.total))"
$mine = Invoke-Api GET "/api/app/order/page?statuses=5,6&pageNum=1&pageSize=20" $null $UT
Assert-True ($mine.code -eq 0 -and $mine.data.total -ge 3) "我的订单(已完成/已取消) total >= 3"
$dash = Invoke-Api GET "/api/admin/report/dashboard" $null $AT
Assert-True ($dash.code -eq 0 -and $dash.data.turnover.Count -eq 7 -and $dash.data.topDishes.Count -ge 1) "工作台数据：7 日趋势 + TOP"
Assert-True ([decimal]$dash.data.today.turnover -gt 0) "今日营业额 > 0 ($($dash.data.today.turnover))"
$tv = Invoke-Api GET "/api/admin/report/turnover?begin=$((Get-Date).AddDays(-6).ToString('yyyy-MM-dd'))&end=$((Get-Date).ToString('yyyy-MM-dd'))" $null $AT
Assert-True ($tv.code -eq 0 -and $tv.data.Count -eq 7) "营业额趋势 7 天"
$bill = Invoke-Api GET "/api/admin/table/$($tableA03.id)/orders" $null $AT
Assert-True ($bill.code -eq 0 -and $bill.data.Count -ge 1) "A03 当前账单"
$cat = Invoke-Api POST "/api/admin/category" @{ name = "冒烟分类$(Get-Random)"; type = 1; sort = 99 } $AT
Assert-Ok $cat "新增分类"
$dish = Invoke-Api POST "/api/admin/dish" @{ categoryId = $cat.data.id; name = "冒烟菜品$(Get-Random)"; price = 9.9; flavors = @(@{ name = "辣度"; value = @("微辣", "中辣") }); status = 0 } $AT
Assert-Ok $dish "新增菜品（含口味）"
$dget = Invoke-Api GET "/api/admin/dish/$($dish.data.id)" $null $AT
Assert-True ($dget.data.flavors[0].value.Count -eq 2) "菜品口味回读"
Assert-Fail (Invoke-Api DELETE "/api/admin/category/$($cat.data.id)" $null $AT) "分类下有菜品不能删除"
Assert-Ok (Invoke-Api DELETE "/api/admin/dish/$($dish.data.id)" $null $AT) "删除停售菜品"
Assert-Ok (Invoke-Api DELETE "/api/admin/category/$($cat.data.id)" $null $AT) "删除空分类"
Assert-Fail (Invoke-Api PUT "/api/admin/shop/config" @{ name = "x"; deliveryFee = 1; minDeliveryAmount = 1; packingFee = 1 } $ST) "STAFF 修改门店配置 → 拒绝"
Assert-Ok (Invoke-Api PUT "/api/admin/shop/status" @{ openStatus = 0 } $ST) "STAFF 切换营业状态（打烊）"
Assert-Fail (Invoke-Api POST "/api/app/order/submit" @{ orderType = 3; phone = "13800000001"; items = @(@{ dishId = $rice.id; number = 1 }) } $UT) "打烊后不能下单"
Assert-Ok (Invoke-Api PUT "/api/admin/shop/status" @{ openStatus = 1 } $AT) "恢复营业"

Write-Host ""
Write-Host "结果：PASS=$($script:pass)  FAIL=$($script:fail)" -ForegroundColor $(if ($script:fail -eq 0) { "Green" } else { "Red" })
exit $(if ($script:fail -eq 0) { 0 } else { 1 })
