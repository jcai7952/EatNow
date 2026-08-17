# EatNow 餐饮点餐系统

连锁餐饮点餐软件（v2），三端齐备：**堂食扫码点餐**为核心，同时支持**外卖配送**（骑手端）与**到店自取**；**多门店**（总部 + 分店）、服务端购物车、优惠券与会员积分、评价、地图定位与配送范围、WebSocket 实时推送、云打印小票；支付 / 短信 / 打印机均为"provider 可切换"（默认 mock，填入凭据即可接入微信支付 V3、阿里云短信、飞鹅云打印）。

| 端 | 目录 | 技术栈 | 默认端口 |
|---|---|---|---|
| 后端 | `eatnow-server` | Java 21 · Spring Boot 3.3.5 · MyBatis-Plus 3.5.7 · Sa-Token 1.39 · Flyway · Knife4j · WebSocket · WxJava(微信支付) · 阿里云短信 SDK · MySQL 8 | 8080 |
| 商家管理后台 | `eatnow-admin` | Vue 3.5 · Vite 6 · TypeScript · Element Plus 2.9 · Pinia · ECharts | 5310 |
| 顾客 / 骑手小程序 | `eatnow-uniapp` | uni-app（Vue 3 · `<script setup>` · Pinia），H5 / 微信小程序 | H5 5320 |
| 基础设施 | `docker-compose.yml` | MySQL 8.0（容器 `eatnow-mysql`，库 `eatnow`） | 3309 |

设计与接口契约：[docs/V2-DESIGN.md](docs/V2-DESIGN.md)。

## 功能一览

**顾客小程序（eatnow-uniapp）**
- 门店：门店列表（按距离排序、评分）、切换门店；扫桌台二维码 / `?shopId=&tableId=` 链接冷启动直接进入对应门店的堂食模式
- 点餐：分类 + 菜品/套餐、多口味规格、购物车（本地 + 登录后与服务端同步）、售罄/打烊控制
- 结算：堂食桌号 / 外卖地址（定位、配送范围校验）/ 自取电话、送达时间、餐具、备注；**优惠券选择、积分抵扣**，费用明细
- 支付：按后端 provider 分流 —— `mock` 弹窗确认即成功；`wechat` 走 `uni.requestPayment`（小程序端）；未付订单 15 分钟自动取消
- 订单：列表 / 详情（状态时间线、取餐号 / 桌号、骑手信息、券与积分明细、WebSocket 实时刷新）、取消 / 确认完成 / 再来一单 / **评价**
- 会员：领券中心、我的优惠券、积分明细与规则、门店评价列表；地址簿（定位）、资料、手机验证码登录、微信一键登录（小程序端）
- **骑手端**（同一小程序内）：手机验证码登录、在线开关、今日统计、待抢单 / 进行中 / 已完成，抢单 → 取餐 → 送达

**商家管理后台（eatnow-admin）**
- 角色：`SUPER` 总部（可切换任意门店，管理门店与系统设置）/ `ADMIN` 门店管理员 / `STAFF` 门店员工；顶部门店切换器
- 工作台、订单管理（券/积分明细、骑手派单、重打小票、WebSocket 新单通知 + 蜂鸣）、后厨看板（实时刷新）
- 桌台管理（二维码含门店与桌台）、菜单管理（分类 / 菜品 / 套餐）、顾客、员工（门店归属）
- **门店管理**（经纬度、配送范围、打印机 SN）、**系统设置**（二维码基址、积分规则、provider 状态）、**优惠券**（全门店 / 指定门店，领取记录）、**评价管理**（回复 / 隐藏）、**骑手管理**、**打印记录**、门店设置（测试打印）、数据统计

**后端（eatnow-server）**
- 统一响应 `{code, msg, data}`（`code=0` 成功），Knife4j 文档 `http://localhost:8080/doc.html`
- Sa-Token 单实例三身份：管理员 `a_{id}`（角色 / 门店存 Session）、顾客 `u_{id}`、骑手 `r_{id}`；门店上下文由 `X-Shop-Id` 头 / `shopId` 参数 / 管理员归属解析（`ShopContext`）
- 订单状态机：`1待支付 → 2待接单 → 3制作中 → 4已出餐(堂食已上菜/自取待取餐/外卖待骑手取餐→配送中) → 5已完成`，任意非终态 → `6已取消`（已付则退款）；条件更新防并发；库存提交预扣、取消回补；优惠券锁定 / 释放，积分抵扣 / 获得 / 退回；每日取餐号；桌台状态联动；外卖配送范围（Haversine）
- WebSocket `/ws/admin`（按门店，SUPER 全收）/ `/ws/app`（按顾客）推送新单与状态变化；支付成功后异步打印小票
- Flyway：`V1__init.sql` 建表、`V2__seed.sql` 演示数据、`V3__v2_multi_shop.sql` v2 结构 + 第二家门店 / 优惠券 / 骑手 / 评价种子

## 快速启动

> 前置：JDK 21、Maven 3.9、Node 18+、Docker Desktop。本机 3306/3307/3308 已被其他项目占用，因此 EatNow 的 MySQL 映射到 **3309**。

```bash
# 1. 启动 MySQL（首次会自动建库 eatnow）
docker compose up -d

# 2. 启动后端（Flyway 自动建表 + 灌入演示数据）
cd eatnow-server
mvn -DskipTests package
java -jar target/eatnow-server-1.0.0.jar
#   接口文档 http://localhost:8080/doc.html
#   注：Windows 中文路径下 mvn spring-boot:run 可能因 fork JVM 参数编码问题报 ClassNotFound，建议 IDE 运行或如上打包运行

# 3. 商家管理后台
cd eatnow-admin
npm install
npm run dev            # http://localhost:5310

# 4. 顾客 / 骑手端（H5 预览）
cd eatnow-uniapp
npm install
npm run dev:h5         # http://localhost:5320
```

### 演示账号

| 端 | 账号 | 密码 / 验证码 | 说明 |
|---|---|---|---|
| 管理后台 | `admin` | `admin123` | SUPER 总部：可切换门店、门店管理、系统设置、优惠券等 |
| 管理后台 | `staff` | `admin123` | STAFF，仅总店，看不到员工 / 门店管理 |
| 顾客端 | 手机号 `13800000001` / `13800000002` | 验证码 `123456` | 任意 11 位手机号均可自动注册；演示顾客有初始积分 |
| 骑手端 | 手机号 `13700000001`（总店）/ `13700000003`（滨江店） | 验证码 `123456` | 小程序"我的 → 骑手入口" |

演示门店：`EatNow 食光小馆`（id 1）与 `EatNow 食光小馆（滨江店）`（id 2，含独立菜单 / 桌台 / 开业券）。

### 体验路径（端到端）

1. 后台（admin）→ 桌台管理 → "二维码"，链接形如 `http://localhost:5320/#/pages/menu/menu?shopId=1&tableId=1`；顶部可切换到滨江店查看其桌台 / 菜单 / 订单
2. 浏览器打开该链接 → 点菜 → 去结算 → 登录（`13800000001` / `123456`）→ 结算页选择优惠券 / 打开积分抵扣 → 提交 → 模拟支付
3. 后台立即收到 WebSocket 新单通知（任意页面），后厨看板 / 订单列表自动刷新 → 接单 → 出餐 → 完成；打印记录中出现小票（log 通道）
4. 顾客端订单详情实时刷新为对应状态 → 已完成后"去评价"→ 获得积分；"我的"查看优惠券 / 积分明细
5. 外卖单：结算选地址（可"定位"，超出门店配送范围会被拒）→ 支付 → 后台接单 → 骑手端（`13700000001`）抢单 → 后台出餐 → 骑手取餐 → 送达 → 订单完成；后台也可直接"派单"

## 目录结构

```
EatNow/
├─ docker-compose.yml          # MySQL 8 → 3309
├─ docs/V2-DESIGN.md           # v2 设计与接口契约
├─ tools/GenAssets.java        # 生成 tabBar 图标与种子菜品占位图（java tools/GenAssets.java）
├─ eatnow-server/
│  └─ src/main/java/com/eatnow/
│     ├─ common/               # Result / PageResult / BaseEntity / LoginHelper(三身份) / ShopContext / GeoUtil / enums
│     ├─ config/               # MyBatis-Plus / Jackson / CORS+上传映射 / Sa-Token 路由鉴权 / 门店上下文拦截器 / WebSocket / Async / 全局异常
│     └─ module/
│        ├─ auth               # 管理员 / 顾客 / 骑手登录，sms(SmsService: mock | aliyun)
│        ├─ shop · setting     # 门店（多门店 CRUD、评分、距离）、系统设置(sys_setting)
│        ├─ table · menu       # 桌台（按门店）、分类 / 菜品(口味 JSON) / 套餐 / 顾客端菜单
│        ├─ cart · coupon      # 服务端购物车；优惠券模板 / 用户券 / 积分流水
│        ├─ order              # 订单状态机、支付(PaymentService: mock | wechat + 回调)、骑手流转、取餐号、超时取消、看板
│        ├─ review · rider     # 评价（回复 / 隐藏 / 门店评分）、骑手
│        ├─ push · print       # WebSocket 推送(/ws/admin, /ws/app)、小票打印(PrinterService: log | feieyun)
│        ├─ user · employee    # 顾客（积分）与地址簿（坐标）、员工（门店归属）
│        └─ report · upload    # 报表聚合（按门店）、图片上传
│     └─ resources/db/migration # V1__init.sql / V2__seed.sql / V3__v2_multi_shop.sql
├─ eatnow-admin/src/
│  ├─ api/ · utils/request.ts  # 接口封装（baseURL /api，Authorization + X-Shop-Id 头）、utils/ws.ts（WebSocket）
│  ├─ router/ · stores/        # 静态路由 + 角色过滤（SUPER/ADMIN/STAFF）、门店上下文 store
│  ├─ layout/ · components/    # 布局（门店切换器、WS 通知）、分页、图片上传、订单抽屉（派单 / 重打）
│  └─ views/                   # dashboard / order(list,kitchen) / table / menu / marketing(coupon) / review / rider / customer / employee / report / print / shop / shops / setting
└─ eatnow-uniapp/src/
   ├─ config.js · utils/       # BASE_URL、请求封装（X-Shop-Id）、骑手端请求、ws、格式化、订单操作
   ├─ store/                   # user（登录态）、cart（购物车 + 门店 + 用餐模式，服务端同步）
   ├─ api/ · pages/            # index / shop / menu / order(checkout,list,detail,review) / coupon / points / review / mine / rider
   └─ static/tabbar/           # tabBar 图标
```

## 微信小程序

- 本机未安装微信开发者工具时，用 H5 模式验证；小程序包可编译：`npm run build:mp-weixin`（产物 `eatnow-uniapp/dist/build/mp-weixin`），或 `npm run dev:mp-weixin`
- 微信开发者工具 → 导入项目 → 选择上述目录 → AppID 使用测试号（`manifest.json` 中 `mp-weixin.appid` 留空）→ 详情中勾选"不校验合法域名"
- 真机预览需把 `eatnow-uniapp/src/config.js` 中的 `BASE_URL` / `STATIC_BASE` 改为电脑局域网 IP
- 定位 / 选点已在 `manifest.json` 声明 `scope.userLocation` 与 `requiredPrivateInfos`（getLocation / chooseLocation）
- 接入真实微信登录：`app.wx.mock=false` 并填写 `appid/secret`

## 配置说明（eatnow-server/src/main/resources/application.yml）

| 配置 | 默认 | 说明 |
|---|---|---|
| `spring.datasource.url` | `localhost:3309/eatnow` | 也可指向本机 MySQL 5.7（SQL 已兼容） |
| `app.upload-dir` | `./data/upload` | 上传目录，通过 `/upload/**` 访问 |
| `app.wx.mock` | `true` | 微信登录 mock：openid = `mock_` + code |
| `app.order.pay-timeout-minutes` | `15` | 未支付订单自动取消时长（演示可调为 1） |
| `app.pay.provider` | `mock` | `wechat` 时填写 `app.pay.wechat.*`（小程序 appid、mchId、apiV3Key、商户私钥 / 证书路径、公网 notifyUrl）；回调 `POST /api/pay/wechat/notify`、退款回调 `/refund-notify` |
| `app.sms.provider` | `mock`（验证码 `123456`） | `aliyun` 时填写 `app.sms.aliyun.*`（accessKeyId / secret / signName / templateCode）；60 秒内不可重发，5 分钟有效 |
| `app.printer.provider` | `log`（仅记录） | `feieyun` 时填写 `app.printer.feieyun.user/ukey`，并在门店设置里配置打印机 SN；`app.printer.auto-print` 控制支付后自动打印 |
| `sa-token.timeout` | 7 天 | 会话保存在内存，后端重启需重新登录（可按需接 Redis） |

系统设置（后台"系统设置"，存于 `sys_setting`）：`qr_base_url` 二维码基址、`points_earn_rate` 每消费 1 元得几分、`points_deduct_per_yuan` 多少积分抵 1 元、`points_max_deduct_ratio` 积分最多抵扣商品金额比例、`review_reward_points` 评价奖励积分。

## 版本

- v1（2026-08-16）：单店堂食扫码 / 外卖 / 自取、模拟支付
- v2（2026-08-17）：多门店、服务端购物车、优惠券 + 积分、评价、骑手端、定位与配送范围、WebSocket、微信支付 / 短信 / 打印 provider 接入
