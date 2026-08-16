# EatNow 餐饮点餐系统

单商家餐饮点餐软件，三端齐备：**堂食扫码点餐**为核心，同时支持**外卖配送**与**到店自取**，支付为模拟支付（预留支付接口，可替换为微信支付）。

| 端 | 目录 | 技术栈 | 默认端口 |
|---|---|---|---|
| 后端 | `eatnow-server` | Java 21 · Spring Boot 3.3.5 · MyBatis-Plus 3.5.7 · Sa-Token 1.39 · Flyway · Knife4j · MySQL 8 | 8080 |
| 商家管理后台 | `eatnow-admin` | Vue 3.5 · Vite 6 · TypeScript · Element Plus 2.9 · Pinia · ECharts | 5310 |
| 顾客小程序 | `eatnow-uniapp` | uni-app（Vue 3 · `<script setup>` · Pinia），H5 / 微信小程序 | H5 5320 |
| 基础设施 | `docker-compose.yml` | MySQL 8.0（容器 `eatnow-mysql`，库 `eatnow`） | 3309 |

## 功能一览

**顾客小程序（eatnow-uniapp）**
- 首页：门店信息 / 营业状态 / 公告，三种下单入口（扫码点餐 · 外卖 · 到店自取），招牌推荐与热销榜
- 点餐：分类 + 菜品/套餐列表、多口味规格选择、购物车（本地持久化）、售罄/打烊控制；扫桌台二维码或 `?tableId=` 链接冷启动直接进入堂食模式
- 结算：堂食桌号 / 外卖地址 / 自取电话、送达或取餐时间、餐具、备注、费用明细（打包费、配送费、起送价校验）
- 支付：模拟支付（弹窗确认即支付成功，未付订单 15 分钟自动取消）
- 订单：列表（全部 / 待支付 / 进行中 / 已完成 / 已取消）、详情（状态时间线、取餐号/桌号、费用、进行中自动轮询）、取消 / 确认完成 / 再来一单
- 地址簿、个人资料（头像上传）、手机验证码登录（演示验证码 `123456`）、微信一键登录（小程序端）

**商家管理后台（eatnow-admin）**
- 工作台：今日营业额 / 订单 / 客单价等概览，近 7 日营业额趋势、订单类型占比、热销 TOP5
- 订单管理：状态 Tab 筛选、详情抽屉、接单 / 拒单（退款）/ 出餐 / 完成 / 取消；全局新单提醒（轮询 + 角标 + 蜂鸣）
- 后厨看板：待接单 / 制作中 两列大卡片，5 秒自动刷新，一键接单 / 出餐
- 桌台管理：桌台卡片与状态（空闲 / 使用中 / 待清理）、当前账单、清台、**桌台二维码生成 / 下载 / 批量打印**
- 菜单管理：分类、菜品（图片上传、口味规格、库存、推荐、起售停售）、套餐（组合菜品）
- 顾客管理、员工管理（ADMIN）、数据统计（区间报表）、门店设置（营业状态、配送费 / 起送价 / 打包费、公告、二维码基址）

**后端（eatnow-server）**
- 统一响应 `{code, msg, data}`（`code=0` 成功），Knife4j 文档 `http://localhost:8080/doc.html`
- Sa-Token 单实例双身份：管理员 `a_{id}` / 顾客 `u_{id}`，`/api/admin/**` 需管理员，`/api/app/order|address|user/**` 需顾客登录
- 订单状态机：`1待支付 → 2待接单 → 3制作中 → 4已出餐(堂食已上菜/自取待取餐/外卖配送中) → 5已完成`，任意非终态 → `6已取消`（已付则退款）；所有流转为条件更新，库存提交时预扣、取消回补，每日取餐号 `daily_seq`，堂食支付后桌台自动"使用中"、结束后"待清理"
- Flyway 自动建表 + 演示数据（`V1__init.sql` / `V2__seed.sql`），管理员明文密码启动时自动升级 BCrypt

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

# 4. 顾客端（H5 预览）
cd eatnow-uniapp
npm install
npm run dev:h5         # http://localhost:5320
```

### 演示账号

| 端 | 账号 | 密码 / 验证码 | 说明 |
|---|---|---|---|
| 管理后台 | `admin` | `admin123` | ADMIN，可管理员工与门店设置 |
| 管理后台 | `staff` | `admin123` | STAFF，看不到员工管理，不可改门店设置 |
| 顾客端 | 手机号 `13800000001` / `13800000002` | 验证码 `123456` | 任意 11 位手机号均可自动注册 |

### 体验路径（端到端）

1. 后台 → 桌台管理 → 任选桌台"二维码"，链接形如 `http://localhost:5320/#/pages/menu/menu?tableId=1`（微信里扫码即打开 H5；小程序里用首页"扫码点餐"）
2. 浏览器打开该链接（或在 H5 首页"扫码点餐"里输入桌号 `A01`）→ 点菜 → 去结算 → 登录（`13800000001` / `123456`）→ 提交 → 模拟支付
3. 后台"后厨看板"5 秒内出现该单 → 接单 → 出餐（堂食显示"上菜"）→ 完成；桌台自动变"待清理"→ 清台
4. 顾客端订单详情自动刷新为对应状态；再下一单即"加菜"（同桌多单）

## 目录结构

```
EatNow/
├─ docker-compose.yml          # MySQL 8 → 3309
├─ tools/GenAssets.java        # 生成 tabBar 图标与种子菜品占位图（java tools/GenAssets.java）
├─ eatnow-server/
│  └─ src/main/java/com/eatnow/
│     ├─ common/               # Result / PageResult / PageQuery / BaseEntity / LoginHelper / enums
│     ├─ config/               # MyBatis-Plus / Jackson(Long→String) / CORS+上传映射 / Sa-Token 路由鉴权 / 全局异常 / 密码升级
│     └─ module/
│        ├─ auth               # 管理员登录、手机验证码登录、微信登录（mock）
│        ├─ shop · table       # 门店配置、桌台（状态联动、当前账单、清台）
│        ├─ menu               # 分类 / 菜品(口味 JSON) / 套餐 / 顾客端菜单
│        ├─ order              # 订单状态机、Mock 支付(PaymentService)、取餐号、超时取消、看板统计
│        ├─ user · employee    # 顾客与地址簿、员工与个人
│        ├─ report · upload    # 报表聚合、图片上传
│     └─ resources/db/migration # V1__init.sql 建表、V2__seed.sql 演示数据
├─ eatnow-admin/src/
│  ├─ api/ · utils/request.ts  # 接口封装（baseURL /api，Authorization 头）
│  ├─ router/ · stores/        # 静态路由 + 角色过滤（ADMIN/STAFF）
│  ├─ layout/ · components/    # 布局（新单提醒轮询）、分页、图片上传、订单抽屉
│  └─ views/                   # login / dashboard / order(list,kitchen) / table / menu(category,dish,setmeal) / customer / employee / report / shop
└─ eatnow-uniapp/src/
   ├─ config.js · utils/       # BASE_URL（H5 代理 / 小程序绝对地址）、请求封装、格式化
   ├─ store/                   # user（登录态）、cart（购物车 + 用餐模式/桌台）
   ├─ api/ · pages/            # index / menu / order(checkout,list,detail) / mine(login,profile,address,address-edit)
   └─ static/tabbar/           # tabBar 图标
```

## 微信小程序

- 本机未安装微信开发者工具时，用 H5 模式验证；小程序包可编译：`npm run build:mp-weixin`（产物 `eatnow-uniapp/dist/build/mp-weixin`），或 `npm run dev:mp-weixin`（产物 `dist/dev/mp-weixin`）
- 微信开发者工具 → 导入项目 → 选择上述目录 → AppID 使用测试号（`manifest.json` 中 `mp-weixin.appid` 留空）→ 详情中勾选"不校验合法域名"
- 真机预览需把 `eatnow-uniapp/src/config.js` 中的 `BASE_URL` / `STATIC_BASE` 改为电脑局域网 IP
- 接入真实微信登录：`application.yml` 里 `app.wx.mock=false` 并填写 `appid/secret`（后端调用 `jscode2session`）
- 接入真实支付：实现 `com.eatnow.module.order.payment.PaymentService`（现为 `MockPaymentService`），小程序端在 `pages/order/checkout.vue` 的支付步骤改调 `uni.requestPayment`

## 配置说明（eatnow-server/src/main/resources/application.yml）

| 配置 | 默认 | 说明 |
|---|---|---|
| `spring.datasource.url` | `localhost:3309/eatnow` | 也可指向本机 MySQL 5.7（SQL 已兼容） |
| `app.upload-dir` | `./data/upload` | 上传目录，通过 `/upload/**` 访问 |
| `app.wx.mock` | `true` | 微信登录 mock：openid = `mock_` + code |
| `app.sms-mock` | `true` | 短信 mock，验证码 `123456` |
| `app.order.pay-timeout-minutes` | `15` | 未支付订单自动取消时长（演示可调为 1） |
| `sa-token.timeout` | 7 天 | 会话保存在内存，后端重启需重新登录（可按需接 Redis） |

## 明确未做（后续扩展）

真实微信支付/退款、真实短信、地图定位与配送范围、骑手端、优惠券/会员积分、评价、服务端购物车、WebSocket 推送、打印机对接、多门店。
