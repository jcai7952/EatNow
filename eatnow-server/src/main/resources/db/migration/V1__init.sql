-- ============================================================
-- EatNow 餐饮点餐系统 - 建表脚本（MySQL 5.7+ / 8.0，utf8mb4）
-- ============================================================
SET NAMES utf8mb4;

-- 管理端员工
CREATE TABLE admin_user (
  id              BIGINT       NOT NULL COMMENT '主键',
  username        VARCHAR(50)  NOT NULL COMMENT '登录名',
  password        VARCHAR(100) NOT NULL COMMENT '密码(BCrypt)',
  name            VARCHAR(50)  NOT NULL COMMENT '姓名',
  phone           VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
  avatar          VARCHAR(255) DEFAULT NULL COMMENT '头像',
  role            VARCHAR(20)  NOT NULL DEFAULT 'STAFF' COMMENT '角色 ADMIN/STAFF',
  status          TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
  last_login_time DATETIME     DEFAULT NULL,
  create_time     DATETIME     DEFAULT NULL,
  update_time     DATETIME     DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_admin_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='管理端员工';

-- 顾客（小程序用户）
CREATE TABLE app_user (
  id              BIGINT       NOT NULL COMMENT '主键',
  openid          VARCHAR(64)  DEFAULT NULL COMMENT '微信 openid',
  phone           VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
  nickname        VARCHAR(50)  DEFAULT NULL COMMENT '昵称',
  avatar          VARCHAR(255) DEFAULT NULL COMMENT '头像',
  gender          TINYINT      NOT NULL DEFAULT 0 COMMENT '0未知 1男 2女',
  status          TINYINT      NOT NULL DEFAULT 1 COMMENT '1正常 0禁用',
  last_login_time DATETIME     DEFAULT NULL,
  create_time     DATETIME     DEFAULT NULL,
  update_time     DATETIME     DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_app_user_openid (openid),
  UNIQUE KEY uk_app_user_phone (phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='顾客';

-- 门店配置（单行 id=1）
CREATE TABLE shop_config (
  id                  BIGINT        NOT NULL COMMENT '主键(固定 1)',
  name                VARCHAR(100)  NOT NULL COMMENT '门店名称',
  logo                VARCHAR(255)  DEFAULT NULL COMMENT 'logo',
  phone               VARCHAR(20)   DEFAULT NULL COMMENT '联系电话',
  address             VARCHAR(255)  DEFAULT NULL COMMENT '门店地址',
  announcement        VARCHAR(500)  DEFAULT NULL COMMENT '公告',
  business_hours      VARCHAR(50)   DEFAULT NULL COMMENT '营业时间，如 10:00-22:00',
  open_status         TINYINT       NOT NULL DEFAULT 1 COMMENT '1营业中 0已打烊',
  delivery_fee        DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '配送费',
  min_delivery_amount DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '起送金额',
  packing_fee         DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '打包费(外卖/自取每单)',
  qr_base_url         VARCHAR(255)  DEFAULT NULL COMMENT '桌台二维码基址',
  create_time         DATETIME      DEFAULT NULL,
  update_time         DATETIME      DEFAULT NULL,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='门店配置';

-- 桌台
CREATE TABLE dining_table (
  id          BIGINT       NOT NULL COMMENT '主键',
  table_no    VARCHAR(20)  NOT NULL COMMENT '桌号',
  area        VARCHAR(50)  DEFAULT NULL COMMENT '区域',
  seats       INT          NOT NULL DEFAULT 4 COMMENT '座位数',
  status      TINYINT      NOT NULL DEFAULT 0 COMMENT '0空闲 1使用中 2待清理',
  sort        INT          NOT NULL DEFAULT 0 COMMENT '排序',
  remark      VARCHAR(255) DEFAULT NULL,
  create_time DATETIME     DEFAULT NULL,
  update_time DATETIME     DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_table_no (table_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='桌台';

-- 分类（菜品分类 / 套餐分类）
CREATE TABLE category (
  id          BIGINT      NOT NULL COMMENT '主键',
  name        VARCHAR(50) NOT NULL COMMENT '分类名',
  type        TINYINT     NOT NULL DEFAULT 1 COMMENT '1菜品分类 2套餐分类',
  sort        INT         NOT NULL DEFAULT 0 COMMENT '排序',
  status      TINYINT     NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
  create_time DATETIME    DEFAULT NULL,
  update_time DATETIME    DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_category_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='分类';

-- 菜品
CREATE TABLE dish (
  id           BIGINT        NOT NULL COMMENT '主键',
  category_id  BIGINT        NOT NULL COMMENT '分类',
  name         VARCHAR(50)   NOT NULL COMMENT '菜品名',
  price        DECIMAL(10,2) NOT NULL COMMENT '价格',
  image        VARCHAR(255)  DEFAULT NULL COMMENT '图片',
  description  VARCHAR(255)  DEFAULT NULL COMMENT '描述',
  status       TINYINT       NOT NULL DEFAULT 1 COMMENT '1起售 0停售',
  stock        INT           DEFAULT NULL COMMENT '库存，NULL=不限',
  sales        INT           NOT NULL DEFAULT 0 COMMENT '销量',
  is_recommend TINYINT       NOT NULL DEFAULT 0 COMMENT '是否推荐',
  sort         INT           NOT NULL DEFAULT 0 COMMENT '排序',
  flavors      JSON          DEFAULT NULL COMMENT '口味 [{"name":"辣度","value":["微辣","中辣"]}]',
  create_time  DATETIME      DEFAULT NULL,
  update_time  DATETIME      DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_dish_name (name),
  KEY idx_dish_category_status (category_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜品';

-- 套餐
CREATE TABLE setmeal (
  id          BIGINT        NOT NULL COMMENT '主键',
  category_id BIGINT        NOT NULL COMMENT '分类',
  name        VARCHAR(50)   NOT NULL COMMENT '套餐名',
  price       DECIMAL(10,2) NOT NULL COMMENT '价格',
  image       VARCHAR(255)  DEFAULT NULL,
  description VARCHAR(255)  DEFAULT NULL,
  status      TINYINT       NOT NULL DEFAULT 1 COMMENT '1起售 0停售',
  sales       INT           NOT NULL DEFAULT 0 COMMENT '销量',
  sort        INT           NOT NULL DEFAULT 0,
  create_time DATETIME      DEFAULT NULL,
  update_time DATETIME      DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_setmeal_name (name),
  KEY idx_setmeal_category_status (category_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='套餐';

-- 套餐-菜品关系
CREATE TABLE setmeal_dish (
  id          BIGINT        NOT NULL COMMENT '主键',
  setmeal_id  BIGINT        NOT NULL,
  dish_id     BIGINT        NOT NULL,
  name        VARCHAR(50)   NOT NULL COMMENT '菜品名(快照)',
  price       DECIMAL(10,2) NOT NULL COMMENT '菜品价格(快照)',
  copies      INT           NOT NULL DEFAULT 1 COMMENT '份数',
  PRIMARY KEY (id),
  KEY idx_setmeal_dish_setmeal (setmeal_id),
  KEY idx_setmeal_dish_dish (dish_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='套餐菜品';

-- 地址簿
CREATE TABLE address_book (
  id          BIGINT       NOT NULL COMMENT '主键',
  user_id     BIGINT       NOT NULL,
  consignee   VARCHAR(50)  NOT NULL COMMENT '收货人',
  phone       VARCHAR(20)  NOT NULL,
  province    VARCHAR(50)  DEFAULT NULL,
  city        VARCHAR(50)  DEFAULT NULL,
  district    VARCHAR(50)  DEFAULT NULL,
  detail      VARCHAR(255) NOT NULL COMMENT '详细地址',
  label       VARCHAR(20)  DEFAULT NULL COMMENT '标签：家/公司/学校',
  is_default  TINYINT      NOT NULL DEFAULT 0,
  create_time DATETIME     DEFAULT NULL,
  update_time DATETIME     DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_address_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='地址簿';

-- 订单
CREATE TABLE orders (
  id               BIGINT        NOT NULL COMMENT '主键',
  order_no         VARCHAR(32)   NOT NULL COMMENT '订单号',
  user_id          BIGINT        NOT NULL COMMENT '顾客',
  order_type       TINYINT       NOT NULL COMMENT '1堂食 2外卖 3自取',
  status           TINYINT       NOT NULL DEFAULT 1 COMMENT '1待支付 2待接单 3制作中 4已出餐 5已完成 6已取消',
  pay_status       TINYINT       NOT NULL DEFAULT 0 COMMENT '0未支付 1已支付 2已退款',
  pay_method       VARCHAR(20)   DEFAULT NULL COMMENT 'mock/wechat',
  pay_no           VARCHAR(64)   DEFAULT NULL COMMENT '支付流水号',
  table_id         BIGINT        DEFAULT NULL COMMENT '桌台(堂食)',
  table_no         VARCHAR(20)   DEFAULT NULL COMMENT '桌号快照',
  pickup_code      VARCHAR(10)   DEFAULT NULL COMMENT '取餐号(当日序号)',
  address_book_id  BIGINT        DEFAULT NULL,
  consignee        VARCHAR(50)   DEFAULT NULL COMMENT '收货人',
  phone            VARCHAR(20)   DEFAULT NULL COMMENT '联系电话',
  address          VARCHAR(255)  DEFAULT NULL COMMENT '收货地址快照',
  expected_time    DATETIME      DEFAULT NULL COMMENT '预计送达/取餐时间，NULL=立即',
  amount           DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '商品金额',
  packing_fee      DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '打包费',
  delivery_fee     DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '配送费',
  total_amount     DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '实付金额',
  remark           VARCHAR(255)  DEFAULT NULL COMMENT '备注',
  tableware_number INT           DEFAULT NULL COMMENT '餐具数量，-1 按餐量',
  cancel_reason    VARCHAR(255)  DEFAULT NULL,
  pay_time         DATETIME      DEFAULT NULL,
  accept_time      DATETIME      DEFAULT NULL,
  ready_time       DATETIME      DEFAULT NULL,
  complete_time    DATETIME      DEFAULT NULL,
  cancel_time      DATETIME      DEFAULT NULL,
  create_time      DATETIME      DEFAULT NULL COMMENT '下单时间',
  update_time      DATETIME      DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_order_no (order_no),
  KEY idx_orders_user_status (user_id, status),
  KEY idx_orders_status_create (status, create_time),
  KEY idx_orders_table_status (table_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单';

-- 订单明细
CREATE TABLE order_detail (
  id          BIGINT        NOT NULL COMMENT '主键',
  order_id    BIGINT        NOT NULL,
  dish_id     BIGINT        DEFAULT NULL,
  setmeal_id  BIGINT        DEFAULT NULL,
  name        VARCHAR(50)   NOT NULL COMMENT '名称快照',
  image       VARCHAR(255)  DEFAULT NULL,
  flavor      VARCHAR(100)  DEFAULT NULL COMMENT '口味',
  unit_price  DECIMAL(10,2) NOT NULL,
  number      INT           NOT NULL,
  total_price DECIMAL(10,2) NOT NULL,
  PRIMARY KEY (id),
  KEY idx_order_detail_order (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单明细';

-- 每日取餐号序列
CREATE TABLE daily_seq (
  seq_date DATE NOT NULL,
  seq      INT  NOT NULL DEFAULT 0,
  PRIMARY KEY (seq_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='每日取餐号序列';
