# EatNow v2 设计与接口契约

v2 在 v1（单店：堂食扫码 / 外卖 / 自取 / 模拟支付）基础上新增：**多门店（连锁总部 + 分店）、服务端购物车、优惠券 + 会员积分、评价、骑手端、地图定位与配送范围、WebSocket 推送、真实微信支付/退款、真实短信、云打印机对接**。三端共同遵守本文契约。

通用约定不变：响应 `{code:0,msg,data}`；`Authorization` 头放 token；id 为字符串；分页 `{total,list}`。

---

## 1. 多门店（总部 + 分店）

### 1.1 数据
- 新表 `shop`（替代 `shop_config`）：`id,name,logo,phone,address,longitude,latitude,announcement,business_hours,open_status,delivery_fee,min_delivery_amount,packing_fee,delivery_range_km(默认5),printer_sn,status(1启用/0停用),sort`。V3 迁移把 `shop_config` 的行复制为 `shop id=1` 后删除旧表。
- 新表 `sys_setting(setting_key PK, setting_value, remark)`：`qr_base_url`、`points_earn_rate`（每消费 1 元得 N 分，默认 1）、`points_deduct_per_yuan`（N 分抵 1 元，默认 100）、`points_max_deduct_ratio`（积分最多抵扣商品金额比例，默认 0.5）、`review_reward_points`（评价奖励积分，默认 5）。
- 以下表新增 `shop_id BIGINT NOT NULL DEFAULT 1`：`dining_table`（uk 改为 `(shop_id,table_no)`）、`category`（uk `(shop_id,name)`）、`dish`（uk `(shop_id,name)`）、`setmeal`（uk `(shop_id,name)`）、`orders`（索引 `(shop_id,status,create_time)`）；`admin_user.shop_id BIGINT NULL`（NULL = 总部）。
- 角色：`admin_user.role ∈ SUPER(总部) / ADMIN(门店管理员) / STAFF(门店员工)`。种子：`admin` → SUPER(shop_id NULL)，`staff` → STAFF(shop_id 1)。

### 1.2 门店上下文 `ShopContext`
- 后端拦截器解析当前门店：请求头 `X-Shop-Id` → 否则查询参数 `shopId` → 否则登录管理员的 `shop_id`（Session）→ 否则默认 `1`。SUPER 可用 `X-Shop-Id` 切换任意门店；ADMIN/STAFF 强制为自己的 shop_id（忽略头）。所有门店级查询/写入自动带 `shop_id = ShopContext.get()`。
- 顾客端 request 封装统一带 `X-Shop-Id`（来自购物车 store 的当前门店，默认 1）。桌台二维码链接：`{qr_base_url}pages/menu/menu?shopId=1&tableId=1`。

### 1.3 接口
- 管理端：`GET /api/admin/shops`（SUPER 全部；ADMIN/STAFF 仅本店，用于切换器）；`POST /api/admin/shops`、`PUT /api/admin/shops/{id}`、`PUT /api/admin/shops/{id}/status/{status}`、`DELETE /api/admin/shops/{id}`（SUPER；有订单则拒删）；`GET /api/admin/shop/config` / `PUT /api/admin/shop/config`（当前门店，PUT 需 SUPER/ADMIN）；`PUT /api/admin/shop/status {openStatus}`；`GET /api/admin/setting` → `{key:value}`；`PUT /api/admin/setting {key:value}`（SUPER）；`GET /api/admin/setting/providers` → `{pay:'mock|wechat',sms:'mock|aliyun',printer:'log|feieyun'}`。
- 员工：`/api/admin/employee/**` 需 SUPER 或 ADMIN；ADMIN 只能管本店（新增时 shop_id 强制为本店）；DTO 新增 `shopId`（SUPER 可选门店），role 可选 SUPER/ADMIN/STAFF（仅 SUPER 可创建 SUPER）。
- 顾客端：`GET /api/app/shop/list?lng&lat` → `[{id,name,logo,address,phone,openStatus,businessHours,distanceKm|null,rating,reviewCount}]`（按距离升序，无坐标排后）；`GET /api/app/shop/config` → 当前门店（含 `rating,reviewCount,deliveryRangeKm,longitude,latitude`）。
- 鉴权：`/api/admin/shops/**`、`/api/admin/setting/**` → SUPER；`/api/admin/employee/**`、`PUT /api/admin/shop/config`、`/api/admin/coupon/**`、`/api/admin/rider/**` → SUPER 或 ADMIN。

---

## 2. 服务端购物车
- 表 `cart_item(id,user_id,shop_id,dish_id,setmeal_id,name,image,price,flavor,number,create_time,update_time)`，索引 `(user_id,shop_id)`。
- 接口（U，当前门店）：`GET /api/app/cart` → items；`POST /api/app/cart/add {dishId|setmealId,flavor?,number(可负数)}` 合并同菜同口味，数量≤0 删除 → 返回 items；`PUT /api/app/cart/{id} {number}`；`DELETE /api/app/cart/{id}`；`DELETE /api/app/cart`（清空当前门店）；`POST /api/app/cart/sync {items:[{dishId|setmealId,flavor,number}]}`（登录时把本地购物车合并上传，返回合并后 items）。
- 提交订单成功后清空该门店服务端购物车。小程序：登录态下写穿透到服务端，进入点餐页拉取服务端购物车；未登录仅本地。

---

## 3. 优惠券 + 会员积分
- 表 `coupon(id,shop_id NULL=全部门店,name,threshold,amount,total(-1不限),issued,per_user_limit,valid_type(1固定日期/2领取后N天),start_time,end_time,valid_days,status,description)`；`user_coupon(id,user_id,coupon_id,coupon_name,threshold,amount,status(0未用/1已用/2过期),receive_time,expire_time,use_time,order_id)`；`points_log(id,user_id,change_points,balance,type(1消费获得/2抵扣/3退款扣回/4取消退回/5评价奖励),order_id,remark,create_time)`；`app_user` 新增 `points INT DEFAULT 0`。
- `orders` 新增：`user_coupon_id,coupon_amount,points_used,points_amount`；`total_amount = amount + packing_fee + delivery_fee - coupon_amount - points_amount`（不低于 0）。
- 提交 DTO 新增 `userCouponId?`、`usePoints?`（想用的积分数，服务端按规则封顶：≤ 用户余额、抵扣金额 ≤ 商品金额×max_ratio）。提交时锁券（status 1 + order_id）、扣积分（type 2）；任何取消（顾客/商家/超时）退券（status 0, order_id NULL）+ 退积分（type 4）；支付成功得积分 `floor(total_amount×earn_rate)`（type 1）；已付订单取消退款则扣回所得（type 3）；评价奖励 review_reward_points（type 5）。
- 顾客端：`GET /api/app/coupon/center` → 可领券（当前门店 + 全店通用，含 `receivedCount,canReceive`）；`POST /api/app/coupon/{couponId}/receive`；`GET /api/app/coupon/mine?status=0|1|2`；`GET /api/app/coupon/usable?amount=`（当前门店可用券，按 amount 满足门槛过滤）；`GET /api/app/points/log?pageNum&pageSize`；`GET /api/app/points/rule` → `{earnRate,deductPerYuan,maxDeductRatio,reviewRewardPoints}`；`GET /api/app/user/info` 返回 `points`。
- 管理端：`GET /api/admin/coupon/page?name&status`、`POST /api/admin/coupon`、`PUT /{id}`、`PUT /{id}/status/{status}`、`DELETE /{id}`（有领取记录则改为停用）、`GET /api/admin/coupon/{id}/records?pageNum&pageSize`（领取/使用记录含用户手机）。

---

## 4. 评价
- 表 `order_review(id,order_id uk,user_id,shop_id,rating 1-5,content,images JSON,reply,reply_time,status 1显示/0隐藏,create_time,update_time)`；`orders` 新增 `reviewed TINYINT DEFAULT 0`。
- 顾客端：`POST /api/app/review {orderId,rating,content?,images?:[]}`（订单须已完成、本人、未评价；成功后 reviewed=1，奖励积分）；`GET /api/app/review/order/{orderId}`；`GET /api/app/review/list?pageNum&pageSize`（当前门店，status 1，含 `userNickname(脱敏),userAvatar,orderTypeLabel,items(名称拼接)`）。
- 管理端：`GET /api/admin/review/page?rating&pageNum`、`POST /api/admin/review/{id}/reply {reply}`、`PUT /api/admin/review/{id}/status/{status}`。门店 `rating` = 显示中评价均分（1 位小数），`reviewCount`。

---

## 5. 骑手端
- 表 `rider(id,shop_id,name,phone uk,avatar,status 1,online 0,create_time,update_time)`；`orders` 新增 `rider_id,rider_name,delivery_status(0待派单/1待取餐/2配送中/3已送达),assign_time,pickup_time,deliver_time`。
- 登录：`POST /api/auth/rider-login {phone,code}`（短信验证码，mock 123456；骑手须存在且启用）→ loginId `r_{id}`，返回 `{token,userInfo:rider}`；`/api/rider/**` 需 `r_` 身份。
- 骑手接口：`GET /api/rider/profile`；`PUT /api/rider/online {online}`；`GET /api/rider/stats` → `{todayDelivered,todayAmount,doing}`；`GET /api/rider/orders?tab=pool|mine|done&pageNum&pageSize`（pool：本店外卖单 status∈{3,4} 且 delivery_status=0；mine：rider_id=我 且 delivery_status∈{1,2}；done：rider_id=我 且 delivery_status=3）；`POST /api/rider/order/{id}/grab`（0→1，条件更新）；`POST /api/rider/order/{id}/pickup`（1→2，须订单 status=4 已出餐）；`POST /api/rider/order/{id}/deliver`（2→3，同时订单 4→5 已完成）。
- 管理端：`GET /api/admin/rider/page?keyword`、`POST/PUT/DELETE /api/admin/rider(/{id})`、`PUT /{id}/status/{status}`；`POST /api/admin/order/{id}/assign {riderId}`（外卖单 delivery_status 0/1 → 1 并写 rider）。
- 外卖单 status=4 时顾客端文案：delivery_status=2 → "配送中"，否则 "待骑手取餐"；OrderVO 新增 `deliveryStatus,riderName,riderPhone`。

---

## 6. 地图定位与配送范围
- `address_book` 新增 `longitude,latitude DECIMAL(10,6)`；`shop.longitude/latitude/delivery_range_km`。
- 提交外卖单：门店与地址都有坐标时按 Haversine 计算距离，超过 `delivery_range_km` 拒绝 `"超出配送范围（距离 x.x km，配送范围 y km）"`；任一方无坐标则放行。
- 小程序：地址编辑页"定位"（MP：`uni.chooseLocation` 回填地址+坐标；H5：`uni.getLocation` 回填坐标）；门店列表按距离排序；首页显示当前门店与距离。

---

## 7. WebSocket 推送
- 依赖 `spring-boot-starter-websocket`，原生 WebSocket：`/ws/admin?token=`（管理员，按 shop 分组，SUPER 收全部）、`/ws/app?token=`（顾客，按 userId）。握手校验 `StpUtil.getLoginIdByToken`。
- 消息 JSON：`{type:'ORDER',event:'NEW'|'STATUS',orderId,orderNo,shopId,status,statusLabel,orderType,pickupCode,tableNo,totalAmount,ts}`；`{type:'PING'}` 30s 心跳。触发：支付成功 → NEW（管理端）+ STATUS（顾客）；每次状态流转 → STATUS（双方）。
- 前端：管理后台 `utils/ws.ts` 自动重连，Navbar 收到 NEW → 通知+蜂鸣+角标，看板/订单页收到事件刷新（轮询降为 60s 兜底）；小程序订单列表/详情 `uni.connectSocket` 收到事件刷新（轮询兜底）。Vite 代理 `/ws`（ws:true）。

---

## 8. 支付（微信支付 V3 JSAPI）
- 配置 `app.pay.provider: mock|wechat`；`app.pay.wechat.{appid,mchId,apiV3Key,privateKeyPath,privateCertPath,notifyUrl}`。依赖 `weixin-java-pay`。
- `PaymentService`：`prepay(order, openid)`、`refund(order)`。`POST /api/app/order/{id}/pay`：mock → 直接置已支付（同 v1）；wechat → 返回 JSAPI 参数 `{provider:'wechat',timeStamp,nonceStr,package,signType,paySign}`，订单仍待支付，由 `POST /api/pay/wechat/notify` 回调置已支付（复用条件更新，幂等）；退款：`refund` 成功即 pay_status=2，`POST /api/pay/wechat/refund-notify` 兜底。`GET /api/app/pay/provider` → `{provider}`。
- 小程序：provider=wechat 且 MP-WEIXIN → `uni.requestPayment(params)` 后轮询订单状态；H5 提示"请在微信小程序内支付"。

---

## 9. 短信
- 配置 `app.sms.provider: mock|aliyun`；`app.sms.aliyun.{accessKeyId,accessKeySecret,signName,templateCode}`。`SmsService.sendCode(phone)` / `verify(phone,code)`：验证码内存缓存 5 分钟，60 秒内不可重发；mock 固定 `123456`；aliyun 随机 6 位（依赖 `dysmsapi20170525`）。顾客登录与骑手登录共用。

---

## 10. 云打印机（飞鹅云）
- 配置 `app.printer.provider: log|feieyun`、`app.printer.auto-print: true`、`app.printer.feieyun.{user,ukey,url}`；门店 `printer_sn`。表 `print_job(id,shop_id,order_id,content,status 0/1成功/2失败,provider,response,create_time)`。
- `PrinterService.printOrder(order)`：生成 58mm 小票（店名/单号/类型/桌号或取餐号/明细/合计/备注/时间），`@Async` 调用；支付成功自动打印（可关）。管理端：`POST /api/admin/order/{id}/print`（重打）、`POST /api/admin/shop/printer/test`、`GET /api/admin/print/page`。

---

## 11. 管理后台改动
- Navbar：门店切换器（SUPER，选中 shopId 存 localStorage 并作为 `X-Shop-Id` 头，切换后 `location.reload()`）；WS 通知取代 10s 轮询（保留 60s 兜底）。
- 新页面：门店管理（SUPER）、系统设置（SUPER：qr_base_url、积分规则、provider 状态只读）、优惠券、评价管理、骑手管理；订单抽屉增加 券/积分明细、骑手信息、派单、重打小票；员工表单增加门店/角色 SUPER；门店设置增加 经纬度/配送范围/打印机 SN/测试打印；桌台二维码链接带 shopId。

## 12. 小程序改动
- request 头 `X-Shop-Id`；购物车 store 增加 `shopId/shopName` 与服务端同步；新页面：门店列表、领券中心、我的优惠券（可从结算页选择）、积分明细、评价、门店评价列表、骑手登录/工作台；结算页：优惠券选择、积分抵扣、配送范围报错；订单详情：骑手信息、评价入口、WS 刷新；地址编辑：定位；支付按 provider 分流。
