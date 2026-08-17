-- ============================================================
-- EatNow v2：多门店 / 服务端购物车 / 优惠券积分 / 评价 / 骑手 / 定位 / 打印
-- ============================================================
SET NAMES utf8mb4;

-- ---------------------------------------------------------------- 门店（替代 shop_config）
CREATE TABLE shop (
  id                  BIGINT        NOT NULL COMMENT '主键',
  name                VARCHAR(100)  NOT NULL COMMENT '门店名称',
  logo                VARCHAR(255)  DEFAULT NULL,
  phone               VARCHAR(20)   DEFAULT NULL,
  address             VARCHAR(255)  DEFAULT NULL,
  longitude           DECIMAL(10,6) DEFAULT NULL COMMENT '经度',
  latitude            DECIMAL(10,6) DEFAULT NULL COMMENT '纬度',
  announcement        VARCHAR(500)  DEFAULT NULL,
  business_hours      VARCHAR(50)   DEFAULT NULL,
  open_status         TINYINT       NOT NULL DEFAULT 1 COMMENT '1营业中 0已打烊',
  delivery_fee        DECIMAL(10,2) NOT NULL DEFAULT 0,
  min_delivery_amount DECIMAL(10,2) NOT NULL DEFAULT 0,
  packing_fee         DECIMAL(10,2) NOT NULL DEFAULT 0,
  delivery_range_km   DECIMAL(6,2)  NOT NULL DEFAULT 5 COMMENT '配送范围(公里)',
  printer_sn          VARCHAR(50)   DEFAULT NULL COMMENT '云打印机 SN',
  status              TINYINT       NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  sort                INT           NOT NULL DEFAULT 0,
  create_time         DATETIME      DEFAULT NULL,
  update_time         DATETIME      DEFAULT NULL,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='门店';

INSERT INTO shop (id, name, logo, phone, address, longitude, latitude, announcement, business_hours, open_status, delivery_fee, min_delivery_amount, packing_fee, delivery_range_km, printer_sn, status, sort, create_time, update_time)
SELECT id, name, logo, phone, address, 120.129000, 30.281000, announcement, business_hours, open_status, delivery_fee, min_delivery_amount, packing_fee, 5, NULL, 1, 1, create_time, update_time
FROM shop_config;

-- 系统设置（原 shop_config.qr_base_url 迁移到此）
CREATE TABLE sys_setting (
  setting_key   VARCHAR(50)  NOT NULL,
  setting_value VARCHAR(500) DEFAULT NULL,
  remark        VARCHAR(255) DEFAULT NULL,
  PRIMARY KEY (setting_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统设置';

INSERT INTO sys_setting (setting_key, setting_value, remark)
SELECT 'qr_base_url', IFNULL(qr_base_url, 'http://localhost:5320/#/'), '桌台二维码基址' FROM shop_config;
INSERT INTO sys_setting (setting_key, setting_value, remark) VALUES
('points_earn_rate', '1', '每消费 1 元获得积分数'),
('points_deduct_per_yuan', '100', '多少积分抵扣 1 元'),
('points_max_deduct_ratio', '0.5', '积分最多抵扣商品金额比例'),
('review_reward_points', '5', '评价奖励积分');

DROP TABLE shop_config;

-- 第二家演示门店
INSERT INTO shop (id, name, logo, phone, address, longitude, latitude, announcement, business_hours, open_status, delivery_fee, min_delivery_amount, packing_fee, delivery_range_km, printer_sn, status, sort, create_time, update_time) VALUES
(2, 'EatNow 食光小馆（滨江店）', '/seed/logo.png', '0571-86666666', '杭州市滨江区江南大道 588 号', 120.211000, 30.208000, '滨江店新开业，外卖满 30 减 5！', '10:30-21:30', 1, 4.00, 25.00, 2.00, 4, NULL, 1, 2, NOW(), NOW());

-- ---------------------------------------------------------------- 门店维度字段
ALTER TABLE admin_user ADD COLUMN shop_id BIGINT DEFAULT NULL COMMENT '所属门店，NULL=总部' AFTER id;
UPDATE admin_user SET role = 'SUPER', shop_id = NULL WHERE username = 'admin';
UPDATE admin_user SET shop_id = 1 WHERE username <> 'admin';

ALTER TABLE dining_table ADD COLUMN shop_id BIGINT NOT NULL DEFAULT 1 AFTER id;
ALTER TABLE dining_table DROP INDEX uk_table_no, ADD UNIQUE KEY uk_table_shop_no (shop_id, table_no);

ALTER TABLE category ADD COLUMN shop_id BIGINT NOT NULL DEFAULT 1 AFTER id;
ALTER TABLE category DROP INDEX uk_category_name, ADD UNIQUE KEY uk_category_shop_name (shop_id, name);

ALTER TABLE dish ADD COLUMN shop_id BIGINT NOT NULL DEFAULT 1 AFTER id;
ALTER TABLE dish DROP INDEX uk_dish_name, ADD UNIQUE KEY uk_dish_shop_name (shop_id, name);

ALTER TABLE setmeal ADD COLUMN shop_id BIGINT NOT NULL DEFAULT 1 AFTER id;
ALTER TABLE setmeal DROP INDEX uk_setmeal_name, ADD UNIQUE KEY uk_setmeal_shop_name (shop_id, name);

ALTER TABLE orders
  ADD COLUMN shop_id         BIGINT        NOT NULL DEFAULT 1 AFTER id,
  ADD COLUMN user_coupon_id  BIGINT        DEFAULT NULL COMMENT '使用的用户券',
  ADD COLUMN coupon_amount   DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '优惠券抵扣',
  ADD COLUMN points_used     INT           NOT NULL DEFAULT 0 COMMENT '使用积分',
  ADD COLUMN points_amount   DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '积分抵扣金额',
  ADD COLUMN reviewed        TINYINT       NOT NULL DEFAULT 0 COMMENT '是否已评价',
  ADD COLUMN rider_id        BIGINT        DEFAULT NULL,
  ADD COLUMN rider_name      VARCHAR(50)   DEFAULT NULL,
  ADD COLUMN delivery_status TINYINT       NOT NULL DEFAULT 0 COMMENT '0待派单 1待取餐 2配送中 3已送达',
  ADD COLUMN assign_time     DATETIME      DEFAULT NULL,
  ADD COLUMN pickup_time     DATETIME      DEFAULT NULL,
  ADD COLUMN deliver_time    DATETIME      DEFAULT NULL,
  ADD KEY idx_orders_shop_status_create (shop_id, status, create_time),
  ADD KEY idx_orders_rider (rider_id, delivery_status);

-- 滨江店的桌台 / 分类 / 菜品（复制总店菜单，价格略有不同）
INSERT INTO dining_table (id, shop_id, table_no, area, seats, status, sort, remark, create_time, update_time) VALUES
(101, 2, 'A01', '大厅', 4, 0, 1, NULL, NOW(), NOW()),
(102, 2, 'A02', '大厅', 4, 0, 2, NULL, NOW(), NOW()),
(103, 2, 'A03', '大厅', 6, 0, 3, NULL, NOW(), NOW()),
(104, 2, 'A04', '大厅', 2, 0, 4, '靠窗', NOW(), NOW()),
(105, 2, 'B01', '包间', 8, 0, 5, '江景', NOW(), NOW()),
(106, 2, 'B02', '包间', 10, 0, 6, NULL, NOW(), NOW());

INSERT INTO category (id, shop_id, name, type, sort, status, create_time, update_time)
SELECT id + 100, 2, name, type, sort, status, NOW(), NOW() FROM category WHERE shop_id = 1;

INSERT INTO dish (id, shop_id, category_id, name, price, image, description, status, stock, sales, is_recommend, sort, flavors, create_time, update_time)
SELECT id + 100, 2, category_id + 100, name, price + 2, image, description, status, NULL, FLOOR(sales / 2), is_recommend, sort, flavors, NOW(), NOW() FROM dish WHERE shop_id = 1;

INSERT INTO setmeal (id, shop_id, category_id, name, price, image, description, status, sales, sort, create_time, update_time)
SELECT id + 100, 2, category_id + 100, name, price + 5, image, description, status, FLOOR(sales / 2), sort, NOW(), NOW() FROM setmeal WHERE shop_id = 1;

INSERT INTO setmeal_dish (id, setmeal_id, dish_id, name, price, copies)
SELECT id + 100, setmeal_id + 100, dish_id + 100, name, price + 2, copies FROM setmeal_dish WHERE setmeal_id <= 100;

-- ---------------------------------------------------------------- 顾客扩展 / 地址坐标
ALTER TABLE app_user ADD COLUMN points INT NOT NULL DEFAULT 0 COMMENT '积分余额' AFTER gender;
ALTER TABLE address_book
  ADD COLUMN longitude DECIMAL(10,6) DEFAULT NULL AFTER detail,
  ADD COLUMN latitude  DECIMAL(10,6) DEFAULT NULL AFTER longitude;
UPDATE address_book SET longitude = 120.118000, latitude = 30.283000 WHERE id = 1;
UPDATE address_book SET longitude = 120.135000, latitude = 30.271000 WHERE id = 2;
UPDATE address_book SET longitude = 120.150000, latitude = 30.318000 WHERE id = 3;

-- ---------------------------------------------------------------- 服务端购物车
CREATE TABLE cart_item (
  id          BIGINT        NOT NULL,
  user_id     BIGINT        NOT NULL,
  shop_id     BIGINT        NOT NULL DEFAULT 1,
  dish_id     BIGINT        DEFAULT NULL,
  setmeal_id  BIGINT        DEFAULT NULL,
  name        VARCHAR(50)   NOT NULL,
  image       VARCHAR(255)  DEFAULT NULL,
  price       DECIMAL(10,2) NOT NULL,
  flavor      VARCHAR(100)  DEFAULT NULL,
  number      INT           NOT NULL DEFAULT 1,
  create_time DATETIME      DEFAULT NULL,
  update_time DATETIME      DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_cart_user_shop (user_id, shop_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='购物车';

-- ---------------------------------------------------------------- 优惠券 / 积分
CREATE TABLE coupon (
  id             BIGINT        NOT NULL,
  shop_id        BIGINT        DEFAULT NULL COMMENT 'NULL=全部门店通用',
  name           VARCHAR(50)   NOT NULL,
  threshold      DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '满多少可用，0 无门槛',
  amount         DECIMAL(10,2) NOT NULL COMMENT '减免金额',
  total          INT           NOT NULL DEFAULT -1 COMMENT '发放总量，-1 不限',
  issued         INT           NOT NULL DEFAULT 0 COMMENT '已领取',
  per_user_limit INT           NOT NULL DEFAULT 1 COMMENT '每人限领',
  valid_type     TINYINT       NOT NULL DEFAULT 2 COMMENT '1固定日期 2领取后N天',
  start_time     DATETIME      DEFAULT NULL,
  end_time       DATETIME      DEFAULT NULL,
  valid_days     INT           DEFAULT 30,
  status         TINYINT       NOT NULL DEFAULT 1 COMMENT '1上架 0下架',
  description    VARCHAR(255)  DEFAULT NULL,
  create_time    DATETIME      DEFAULT NULL,
  update_time    DATETIME      DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_coupon_shop_status (shop_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='优惠券模板';

CREATE TABLE user_coupon (
  id           BIGINT        NOT NULL,
  user_id      BIGINT        NOT NULL,
  coupon_id    BIGINT        NOT NULL,
  coupon_name  VARCHAR(50)   NOT NULL,
  threshold    DECIMAL(10,2) NOT NULL DEFAULT 0,
  amount       DECIMAL(10,2) NOT NULL,
  status       TINYINT       NOT NULL DEFAULT 0 COMMENT '0未使用 1已使用 2已过期',
  receive_time DATETIME      DEFAULT NULL,
  expire_time  DATETIME      DEFAULT NULL,
  use_time     DATETIME      DEFAULT NULL,
  order_id     BIGINT        DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_user_coupon_user (user_id, status),
  KEY idx_user_coupon_coupon (coupon_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户优惠券';

CREATE TABLE points_log (
  id            BIGINT       NOT NULL,
  user_id       BIGINT       NOT NULL,
  change_points INT          NOT NULL COMMENT '正为增加，负为扣减',
  balance       INT          NOT NULL COMMENT '变动后余额',
  type          TINYINT      NOT NULL COMMENT '1消费获得 2抵扣 3退款扣回 4取消退回 5评价奖励',
  order_id      BIGINT       DEFAULT NULL,
  remark        VARCHAR(100) DEFAULT NULL,
  create_time   DATETIME     DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_points_user (user_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='积分流水';

INSERT INTO coupon (id, shop_id, name, threshold, amount, total, issued, per_user_limit, valid_type, start_time, end_time, valid_days, status, description, create_time, update_time) VALUES
(1, NULL, '新客立减 5 元', 0, 5.00, -1, 0, 1, 2, NULL, NULL, 30, 1, '全门店通用，无门槛', NOW(), NOW()),
(2, NULL, '满 50 减 10', 50.00, 10.00, 1000, 0, 2, 2, NULL, NULL, 15, 1, '全门店通用', NOW(), NOW()),
(3, 2, '滨江店开业 满 30 减 5', 30.00, 5.00, 500, 0, 3, 1, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 30 DAY), NULL, 1, '仅滨江店可用', NOW(), NOW());

-- 演示顾客初始积分
UPDATE app_user SET points = 320 WHERE id = 1;
UPDATE app_user SET points = 80 WHERE id = 2;
INSERT INTO points_log (id, user_id, change_points, balance, type, order_id, remark, create_time) VALUES
(1, 1, 320, 320, 1, NULL, '历史消费累计（演示）', DATE_SUB(NOW(), INTERVAL 1 DAY)),
(2, 2, 80, 80, 1, NULL, '历史消费累计（演示）', DATE_SUB(NOW(), INTERVAL 1 DAY));

-- ---------------------------------------------------------------- 评价
CREATE TABLE order_review (
  id          BIGINT       NOT NULL,
  order_id    BIGINT       NOT NULL,
  user_id     BIGINT       NOT NULL,
  shop_id     BIGINT       NOT NULL DEFAULT 1,
  rating      TINYINT      NOT NULL COMMENT '1-5 星',
  content     VARCHAR(500) DEFAULT NULL,
  images      JSON         DEFAULT NULL,
  reply       VARCHAR(500) DEFAULT NULL,
  reply_time  DATETIME     DEFAULT NULL,
  status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1显示 0隐藏',
  create_time DATETIME     DEFAULT NULL,
  update_time DATETIME     DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_review_order (order_id),
  KEY idx_review_shop (shop_id, status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单评价';

INSERT INTO order_review (id, order_id, user_id, shop_id, rating, content, images, reply, reply_time, status, create_time, update_time) VALUES
(1, 1, 1, 1, 5, '红烧肉入口即化，米饭也很香，扫码点餐很方便！', NULL, '感谢支持，欢迎再来～', DATE_SUB(NOW(), INTERVAL 5 DAY), 1, DATE_SUB(NOW(), INTERVAL 6 DAY), DATE_SUB(NOW(), INTERVAL 5 DAY)),
(2, 4, 2, 1, 4, '家庭套餐分量足，鱼头稍咸。', NULL, NULL, NULL, 1, DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 5 DAY)),
(3, 9, 2, 1, 5, '外卖送得很快，还是热的。', NULL, NULL, NULL, 1, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY));
UPDATE orders SET reviewed = 1 WHERE id IN (1, 4, 9);

-- ---------------------------------------------------------------- 骑手
CREATE TABLE rider (
  id          BIGINT       NOT NULL,
  shop_id     BIGINT       NOT NULL DEFAULT 1,
  name        VARCHAR(50)  NOT NULL,
  phone       VARCHAR(20)  NOT NULL,
  avatar      VARCHAR(255) DEFAULT NULL,
  status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0禁用',
  online      TINYINT      NOT NULL DEFAULT 0 COMMENT '1在线 0离线',
  create_time DATETIME     DEFAULT NULL,
  update_time DATETIME     DEFAULT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_rider_phone (phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='骑手';

INSERT INTO rider (id, shop_id, name, phone, avatar, status, online, create_time, update_time) VALUES
(1, 1, '骑手小王', '13700000001', NULL, 1, 1, NOW(), NOW()),
(2, 1, '骑手小刘', '13700000002', NULL, 1, 0, NOW(), NOW()),
(3, 2, '骑手小陈', '13700000003', NULL, 1, 1, NOW(), NOW());

-- 历史外卖单补骑手信息（已完成的外卖单视为小王配送）
UPDATE orders SET rider_id = 1, rider_name = '骑手小王', delivery_status = 3,
  assign_time = accept_time, pickup_time = ready_time, deliver_time = complete_time
WHERE order_type = 2 AND status = 5;

-- ---------------------------------------------------------------- 打印记录
CREATE TABLE print_job (
  id          BIGINT       NOT NULL,
  shop_id     BIGINT       NOT NULL DEFAULT 1,
  order_id    BIGINT       DEFAULT NULL,
  content     TEXT         DEFAULT NULL,
  status      TINYINT      NOT NULL DEFAULT 0 COMMENT '0待打印 1成功 2失败',
  provider    VARCHAR(20)  DEFAULT NULL,
  response    VARCHAR(255) DEFAULT NULL,
  create_time DATETIME     DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_print_shop (shop_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='打印记录';
