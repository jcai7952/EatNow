-- ============================================================
-- EatNow 演示数据（固定 ID；日期相对当前时间，保证看板"总是最近"）
-- 管理员密码为明文，应用启动时由 PasswordUpgradeRunner 升级为 BCrypt
-- ============================================================
SET NAMES utf8mb4;

-- 门店
INSERT INTO shop_config (id, name, logo, phone, address, announcement, business_hours, open_status, delivery_fee, min_delivery_amount, packing_fee, qr_base_url, create_time, update_time) VALUES
(1, 'EatNow 食光小馆', '/seed/logo.png', '0571-88888888', '杭州市西湖区文三路 88 号 1 层', '欢迎光临食光小馆！扫码点餐更便捷，堂食 / 外卖 / 自取均可下单，外卖满 20 元起送。', '10:00-22:00', 1, 5.00, 20.00, 2.00, 'http://localhost:5320/#/', NOW(), NOW());

-- 管理员（明文密码，启动时自动升级 BCrypt）
INSERT INTO admin_user (id, username, password, name, phone, avatar, role, status, create_time, update_time) VALUES
(1, 'admin', 'admin123', '系统管理员', '13900000000', NULL, 'ADMIN', 1, NOW(), NOW()),
(2, 'staff', 'admin123', '前台小李', '13900000001', NULL, 'STAFF', 1, NOW(), NOW());

-- 顾客
INSERT INTO app_user (id, openid, phone, nickname, avatar, gender, status, create_time, update_time) VALUES
(1, NULL, '13800000001', '演示顾客A', NULL, 1, 1, DATE_SUB(NOW(), INTERVAL 20 DAY), NOW()),
(2, NULL, '13800000002', '演示顾客B', NULL, 2, 1, DATE_SUB(NOW(), INTERVAL 12 DAY), NOW());

INSERT INTO address_book (id, user_id, consignee, phone, province, city, district, detail, label, is_default, create_time, update_time) VALUES
(1, 1, '张三', '13800000001', '浙江省', '杭州市', '西湖区', '文二路 100 号 3 幢 502', '家', 1, NOW(), NOW()),
(2, 1, '张三', '13800000001', '浙江省', '杭州市', '西湖区', '黄龙万科中心 B 座 12 楼', '公司', 0, NOW(), NOW()),
(3, 2, '李四', '13800000002', '浙江省', '杭州市', '拱墅区', '莫干山路 66 号 8-1201', '家', 1, NOW(), NOW());

-- 分类
INSERT INTO category (id, name, type, sort, status, create_time, update_time) VALUES
(1, '招牌热菜', 1, 1, 1, NOW(), NOW()),
(2, '家常小炒', 1, 2, 1, NOW(), NOW()),
(3, '主食米面', 1, 3, 1, NOW(), NOW()),
(4, '汤羹',     1, 4, 1, NOW(), NOW()),
(5, '凉菜小食', 1, 5, 1, NOW(), NOW()),
(6, '饮品',     1, 6, 1, NOW(), NOW()),
(7, '甜品',     1, 7, 1, NOW(), NOW()),
(8, '超值套餐', 2, 8, 1, NOW(), NOW());

-- 菜品（顺序与 tools/GenAssets.java 一致）
INSERT INTO dish (id, category_id, name, price, image, description, status, stock, sales, is_recommend, sort, flavors, create_time, update_time) VALUES
(1,  1, '招牌红烧肉', 48.00, '/seed/dish-01.png', '精选五花肉慢火收汁，肥而不腻', 1, NULL, 326, 1, 1, NULL, NOW(), NOW()),
(2,  1, '剁椒鱼头',   68.00, '/seed/dish-02.png', '新鲜胖头鱼，剁椒鲜辣过瘾',   1, NULL, 210, 1, 2, '[{"name":"辣度","value":["微辣","中辣","特辣"]}]', NOW(), NOW()),
(3,  1, '宫保鸡丁',   32.00, '/seed/dish-03.png', '鸡丁花生，酸甜微辣',         1, NULL, 412, 0, 3, '[{"name":"辣度","value":["不辣","微辣","中辣"]}]', NOW(), NOW()),
(4,  1, '糖醋里脊',   36.00, '/seed/dish-04.png', '外酥里嫩，酸甜开胃',         1, 20,   288, 1, 4, NULL, NOW(), NOW()),
(5,  2, '鱼香肉丝',   28.00, '/seed/dish-05.png', '经典川味，下饭一绝',         1, NULL, 355, 0, 1, '[{"name":"辣度","value":["不辣","微辣","中辣"]}]', NOW(), NOW()),
(6,  2, '麻婆豆腐',   22.00, '/seed/dish-06.png', '麻辣鲜香，嫩滑豆腐',         1, NULL, 298, 0, 2, '[{"name":"辣度","value":["微辣","中辣","特辣"]},{"name":"忌口","value":["不要葱","不要蒜","不要香菜"]}]', NOW(), NOW()),
(7,  2, '青椒土豆丝', 16.00, '/seed/dish-07.png', '爽脆酸辣，家常必点',         1, NULL, 401, 0, 3, '[{"name":"辣度","value":["不辣","微辣"]}]', NOW(), NOW()),
(8,  2, '番茄炒蛋',   18.00, '/seed/dish-08.png', '酸甜可口，老少皆宜',         1, NULL, 520, 0, 4, NULL, NOW(), NOW()),
(9,  3, '扬州炒饭',   20.00, '/seed/dish-09.png', '粒粒分明，配料丰富',         1, NULL, 460, 0, 1, '[{"name":"忌口","value":["不要葱","不要火腿"]}]', NOW(), NOW()),
(10, 3, '牛肉拉面',   26.00, '/seed/dish-10.png', '手工拉面，牛肉厚切',         1, NULL, 380, 1, 2, '[{"name":"辣度","value":["不辣","微辣","中辣"]},{"name":"面量","value":["标准","加量"]}]', NOW(), NOW()),
(11, 3, '葱油拌面',   14.00, '/seed/dish-11.png', '葱香浓郁，简单好味',         1, NULL, 230, 0, 3, NULL, NOW(), NOW()),
(12, 3, '米饭',        2.00, '/seed/dish-12.png', '东北大米',                   1, NULL, 1500, 0, 4, NULL, NOW(), NOW()),
(13, 4, '番茄蛋花汤', 12.00, '/seed/dish-13.png', '开胃解腻',                   1, NULL, 190, 0, 1, NULL, NOW(), NOW()),
(14, 4, '酸辣汤',     15.00, '/seed/dish-14.png', '酸辣适中，暖胃',             1, NULL, 160, 0, 2, '[{"name":"辣度","value":["微辣","中辣"]}]', NOW(), NOW()),
(15, 4, '玉米排骨汤', 38.00, '/seed/dish-15.png', '文火慢炖两小时',             1, NULL, 120, 0, 3, NULL, NOW(), NOW()),
(16, 5, '拍黄瓜',     10.00, '/seed/dish-16.png', '清爽开胃',                   1, NULL, 260, 0, 1, '[{"name":"忌口","value":["不要蒜","不要香菜"]}]', NOW(), NOW()),
(17, 5, '凉拌木耳',   12.00, '/seed/dish-17.png', '脆嫩爽口',                   1, NULL, 140, 0, 2, NULL, NOW(), NOW()),
(18, 5, '椒盐花生',    8.00, '/seed/dish-18.png', '下酒小食',                   1, NULL, 100, 0, 3, NULL, NOW(), NOW()),
(19, 5, '蒜香鸡翅',   26.00, '/seed/dish-19.png', '每日限量，蒜香四溢',         1, 5,    210, 0, 4, NULL, NOW(), NOW()),
(20, 6, '鲜榨橙汁',   15.00, '/seed/dish-20.png', '现榨无添加',                 1, NULL, 300, 0, 1, '[{"name":"温度","value":["常温","加冰"]}]', NOW(), NOW()),
(21, 6, '柠檬红茶',   10.00, '/seed/dish-21.png', '清爽解腻',                   1, NULL, 340, 0, 2, '[{"name":"温度","value":["常温","加冰","热"]},{"name":"甜度","value":["正常糖","少糖","无糖"]}]', NOW(), NOW()),
(22, 6, '冰镇可乐',    6.00, '/seed/dish-22.png', '330ml 罐装',                 1, NULL, 600, 0, 3, NULL, NOW(), NOW()),
(23, 6, '酸梅汤',      8.00, '/seed/dish-23.png', '古法熬制（今日售罄）',       0, NULL, 90,  0, 4, NULL, NOW(), NOW()),
(24, 7, '杨枝甘露',   18.00, '/seed/dish-24.png', '芒果西柚，港式经典',         1, NULL, 150, 0, 1, NULL, NOW(), NOW()),
(25, 7, '红豆双皮奶', 12.00, '/seed/dish-25.png', '奶香浓郁',                   1, NULL, 130, 0, 2, NULL, NOW(), NOW());

-- 套餐
INSERT INTO setmeal (id, category_id, name, price, image, description, status, sales, sort, create_time, update_time) VALUES
(1, 8, '单人超值套餐', 39.00,  '/seed/setmeal-01.png', '一荤一素一饭一饮，超值实惠', 1, 180, 1, NOW(), NOW()),
(2, 8, '双人欢乐套餐', 88.00,  '/seed/setmeal-02.png', '两荤一素一汤两饮，双人首选', 1, 96,  2, NOW(), NOW()),
(3, 8, '家庭聚餐套餐', 168.00, '/seed/setmeal-03.png', '三荤两素一汤，4-6 人聚餐',   1, 42,  3, NOW(), NOW());

INSERT INTO setmeal_dish (id, setmeal_id, dish_id, name, price, copies) VALUES
(1,  1, 3,  '宫保鸡丁',   32.00, 1),
(2,  1, 7,  '青椒土豆丝', 16.00, 1),
(3,  1, 12, '米饭',        2.00, 1),
(4,  1, 22, '冰镇可乐',    6.00, 1),
(5,  2, 1,  '招牌红烧肉', 48.00, 1),
(6,  2, 8,  '番茄炒蛋',   18.00, 1),
(7,  2, 13, '番茄蛋花汤', 12.00, 1),
(8,  2, 12, '米饭',        2.00, 2),
(9,  2, 21, '柠檬红茶',   10.00, 2),
(10, 3, 2,  '剁椒鱼头',   68.00, 1),
(11, 3, 1,  '招牌红烧肉', 48.00, 1),
(12, 3, 5,  '鱼香肉丝',   28.00, 1),
(13, 3, 16, '拍黄瓜',     10.00, 1),
(14, 3, 15, '玉米排骨汤', 38.00, 1),
(15, 3, 12, '米饭',        2.00, 4);

-- 桌台（A03 使用中：对应下方待接单堂食订单；A05 待清理：对应今日已完成堂食订单）
INSERT INTO dining_table (id, table_no, area, seats, status, sort, remark, create_time, update_time) VALUES
(1,  'A01', '大厅', 4,  0, 1,  NULL, NOW(), NOW()),
(2,  'A02', '大厅', 4,  0, 2,  NULL, NOW(), NOW()),
(3,  'A03', '大厅', 4,  1, 3,  NULL, NOW(), NOW()),
(4,  'A04', '大厅', 6,  0, 4,  NULL, NOW(), NOW()),
(5,  'A05', '大厅', 4,  2, 5,  NULL, NOW(), NOW()),
(6,  'A06', '大厅', 6,  0, 6,  NULL, NOW(), NOW()),
(7,  'A07', '大厅', 2,  0, 7,  '靠窗', NOW(), NOW()),
(8,  'A08', '大厅', 2,  0, 8,  '靠窗', NOW(), NOW()),
(9,  'B01', '包间', 8,  0, 9,  '梅厅', NOW(), NOW()),
(10, 'B02', '包间', 10, 0, 10, '兰厅', NOW(), NOW()),
(11, 'B03', '包间', 12, 0, 11, '竹厅', NOW(), NOW()),
(12, 'C01', '露台', 4,  0, 12, NULL, NOW(), NOW());

-- ---------------------------------------------------------------- 订单
SET @t1  = TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 6 DAY), '12:05:00');
SET @t2  = TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 6 DAY), '18:30:00');
SET @t3  = TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '11:50:00');
SET @t4  = TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 5 DAY), '18:10:00');
SET @t5  = TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '12:20:00');
SET @t6  = TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '19:05:00');
SET @t7  = TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '12:00:00');
SET @t8  = TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '18:40:00');
SET @t9  = TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '11:45:00');
SET @t10 = TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 2 DAY), '19:20:00');
SET @t11 = TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '12:10:00');
SET @t12 = TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '18:20:00');
SET @t13 = DATE_SUB(NOW(), INTERVAL 180 MINUTE);
SET @t14 = DATE_SUB(NOW(), INTERVAL 150 MINUTE);
SET @t15 = TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 4 DAY), '13:00:00');
SET @t16 = TIMESTAMP(DATE_SUB(CURDATE(), INTERVAL 1 DAY), '20:30:00');
SET @t17 = DATE_SUB(NOW(), INTERVAL 10 MINUTE);
SET @t18 = DATE_SUB(NOW(), INTERVAL 25 MINUTE);
SET @t19 = DATE_SUB(NOW(), INTERVAL 40 MINUTE);
SET @t20 = DATE_SUB(NOW(), INTERVAL 3 MINUTE);

SET @addr1 = '浙江省杭州市西湖区文二路 100 号 3 幢 502';
SET @addr2 = '浙江省杭州市西湖区黄龙万科中心 B 座 12 楼';
SET @addr3 = '浙江省杭州市拱墅区莫干山路 66 号 8-1201';

INSERT INTO orders (id, order_no, user_id, order_type, status, pay_status, pay_method, pay_no, table_id, table_no, pickup_code, address_book_id, consignee, phone, address, expected_time, amount, packing_fee, delivery_fee, total_amount, remark, tableware_number, cancel_reason, pay_time, accept_time, ready_time, complete_time, cancel_time, create_time, update_time) VALUES
-- 历史已完成
(1,  'SEED000001', 1, 1, 5, 1, 'mock', 'MOCKSEED000001', 1, 'A01', '001', NULL, NULL, '13800000001', NULL, NULL, 52.00, 0.00, 0.00, 52.00, NULL, 2, NULL, DATE_ADD(@t1, INTERVAL 1 MINUTE), DATE_ADD(@t1, INTERVAL 3 MINUTE), DATE_ADD(@t1, INTERVAL 18 MINUTE), DATE_ADD(@t1, INTERVAL 45 MINUTE), NULL, @t1, @t1),
(2,  'SEED000002', 2, 2, 5, 1, 'mock', 'MOCKSEED000002', NULL, NULL, '002', 3, '李四', '13800000002', @addr3, NULL, 52.00, 2.00, 5.00, 59.00, '少放辣', 1, NULL, DATE_ADD(@t2, INTERVAL 1 MINUTE), DATE_ADD(@t2, INTERVAL 2 MINUTE), DATE_ADD(@t2, INTERVAL 25 MINUTE), DATE_ADD(@t2, INTERVAL 55 MINUTE), NULL, @t2, @t2),
(3,  'SEED000003', 1, 3, 5, 1, 'mock', 'MOCKSEED000003', NULL, NULL, '001', NULL, '张三', '13800000001', NULL, NULL, 52.00, 2.00, 0.00, 54.00, NULL, 2, NULL, DATE_ADD(@t3, INTERVAL 1 MINUTE), DATE_ADD(@t3, INTERVAL 2 MINUTE), DATE_ADD(@t3, INTERVAL 15 MINUTE), DATE_ADD(@t3, INTERVAL 30 MINUTE), NULL, @t3, @t3),
(4,  'SEED000004', 2, 1, 5, 1, 'mock', 'MOCKSEED000004', 9, 'B01', '002', NULL, NULL, '13800000002', NULL, NULL, 192.00, 0.00, 0.00, 192.00, '有小孩，米饭软一点', 6, NULL, DATE_ADD(@t4, INTERVAL 1 MINUTE), DATE_ADD(@t4, INTERVAL 2 MINUTE), DATE_ADD(@t4, INTERVAL 25 MINUTE), DATE_ADD(@t4, INTERVAL 80 MINUTE), NULL, @t4, @t4),
(5,  'SEED000005', 1, 2, 5, 1, 'mock', 'MOCKSEED000005', NULL, NULL, '001', 1, '张三', '13800000001', @addr1, NULL, 88.00, 2.00, 5.00, 95.00, NULL, 2, NULL, DATE_ADD(@t5, INTERVAL 1 MINUTE), DATE_ADD(@t5, INTERVAL 3 MINUTE), DATE_ADD(@t5, INTERVAL 22 MINUTE), DATE_ADD(@t5, INTERVAL 50 MINUTE), NULL, @t5, @t5),
(6,  'SEED000006', 1, 1, 5, 1, 'mock', 'MOCKSEED000006', 4, 'A04', '002', NULL, NULL, '13800000001', NULL, NULL, 90.00, 0.00, 0.00, 90.00, NULL, 3, NULL, DATE_ADD(@t6, INTERVAL 1 MINUTE), DATE_ADD(@t6, INTERVAL 2 MINUTE), DATE_ADD(@t6, INTERVAL 20 MINUTE), DATE_ADD(@t6, INTERVAL 60 MINUTE), NULL, @t6, @t6),
(7,  'SEED000007', 2, 3, 5, 1, 'mock', 'MOCKSEED000007', NULL, NULL, '001', NULL, '李四', '13800000002', NULL, NULL, 39.00, 2.00, 0.00, 41.00, NULL, 1, NULL, DATE_ADD(@t7, INTERVAL 1 MINUTE), DATE_ADD(@t7, INTERVAL 2 MINUTE), DATE_ADD(@t7, INTERVAL 12 MINUTE), DATE_ADD(@t7, INTERVAL 25 MINUTE), NULL, @t7, @t7),
(8,  'SEED000008', 2, 1, 5, 1, 'mock', 'MOCKSEED000008', 2, 'A02', '002', NULL, NULL, '13800000002', NULL, NULL, 54.00, 0.00, 0.00, 54.00, NULL, 2, NULL, DATE_ADD(@t8, INTERVAL 1 MINUTE), DATE_ADD(@t8, INTERVAL 3 MINUTE), DATE_ADD(@t8, INTERVAL 18 MINUTE), DATE_ADD(@t8, INTERVAL 50 MINUTE), NULL, @t8, @t8),
(9,  'SEED000009', 2, 2, 5, 1, 'mock', 'MOCKSEED000009', NULL, NULL, '001', 3, '李四', '13800000002', @addr3, NULL, 58.00, 2.00, 5.00, 65.00, NULL, 2, NULL, DATE_ADD(@t9, INTERVAL 1 MINUTE), DATE_ADD(@t9, INTERVAL 2 MINUTE), DATE_ADD(@t9, INTERVAL 24 MINUTE), DATE_ADD(@t9, INTERVAL 52 MINUTE), NULL, @t9, @t9),
(10, 'SEED000010', 1, 1, 5, 1, 'mock', 'MOCKSEED000010', 6, 'A06', '002', NULL, NULL, '13800000001', NULL, NULL, 46.00, 0.00, 0.00, 46.00, NULL, 2, NULL, DATE_ADD(@t10, INTERVAL 1 MINUTE), DATE_ADD(@t10, INTERVAL 2 MINUTE), DATE_ADD(@t10, INTERVAL 15 MINUTE), DATE_ADD(@t10, INTERVAL 40 MINUTE), NULL, @t10, @t10),
(11, 'SEED000011', 1, 3, 5, 1, 'mock', 'MOCKSEED000011', NULL, NULL, '001', NULL, '张三', '13800000001', NULL, NULL, 29.00, 2.00, 0.00, 31.00, NULL, 1, NULL, DATE_ADD(@t11, INTERVAL 1 MINUTE), DATE_ADD(@t11, INTERVAL 2 MINUTE), DATE_ADD(@t11, INTERVAL 10 MINUTE), DATE_ADD(@t11, INTERVAL 22 MINUTE), NULL, @t11, @t11),
(12, 'SEED000012', 2, 1, 5, 1, 'mock', 'MOCKSEED000012', 10, 'B02', '002', NULL, NULL, '13800000002', NULL, NULL, 104.00, 0.00, 0.00, 104.00, NULL, 4, NULL, DATE_ADD(@t12, INTERVAL 1 MINUTE), DATE_ADD(@t12, INTERVAL 3 MINUTE), DATE_ADD(@t12, INTERVAL 22 MINUTE), DATE_ADD(@t12, INTERVAL 70 MINUTE), NULL, @t12, @t12),
(13, 'SEED000013', 2, 1, 5, 1, 'mock', 'MOCKSEED000013', 5, 'A05', '001', NULL, NULL, '13800000002', NULL, NULL, 38.00, 0.00, 0.00, 38.00, NULL, 1, NULL, DATE_ADD(@t13, INTERVAL 1 MINUTE), DATE_ADD(@t13, INTERVAL 2 MINUTE), DATE_ADD(@t13, INTERVAL 14 MINUTE), DATE_ADD(@t13, INTERVAL 40 MINUTE), NULL, @t13, @t13),
(14, 'SEED000014', 1, 2, 5, 1, 'mock', 'MOCKSEED000014', NULL, NULL, '002', 2, '张三', '13800000001', @addr2, NULL, 34.00, 2.00, 5.00, 41.00, '放前台', 1, NULL, DATE_ADD(@t14, INTERVAL 1 MINUTE), DATE_ADD(@t14, INTERVAL 2 MINUTE), DATE_ADD(@t14, INTERVAL 20 MINUTE), DATE_ADD(@t14, INTERVAL 45 MINUTE), NULL, @t14, @t14),
-- 已取消
(15, 'SEED000015', 2, 2, 6, 2, 'mock', 'MOCKSEED000015', NULL, NULL, '003', 3, '李四', '13800000002', @addr3, NULL, 88.00, 2.00, 5.00, 95.00, NULL, 2, '顾客取消：临时有事', DATE_ADD(@t15, INTERVAL 1 MINUTE), NULL, NULL, NULL, DATE_ADD(@t15, INTERVAL 5 MINUTE), @t15, @t15),
(16, 'SEED000016', 1, 1, 6, 0, NULL, NULL, 8, 'A08', NULL, NULL, NULL, '13800000001', NULL, NULL, 8.00, 0.00, 0.00, 8.00, NULL, 1, '超时未支付自动取消', NULL, NULL, NULL, NULL, DATE_ADD(@t16, INTERVAL 15 MINUTE), @t16, @t16),
-- 进行中
(17, 'SEED000017', 1, 1, 2, 1, 'mock', 'MOCKSEED000017', 3, 'A03', '003', NULL, NULL, '13800000001', NULL, NULL, 74.00, 0.00, 0.00, 74.00, '不要香菜', 2, NULL, DATE_ADD(@t17, INTERVAL 1 MINUTE), NULL, NULL, NULL, NULL, @t17, @t17),
(18, 'SEED000018', 2, 2, 3, 1, 'mock', 'MOCKSEED000018', NULL, NULL, '004', 3, '李四', '13800000002', @addr3, NULL, 36.00, 2.00, 5.00, 43.00, NULL, 1, NULL, DATE_ADD(@t18, INTERVAL 1 MINUTE), DATE_ADD(@t18, INTERVAL 3 MINUTE), NULL, NULL, NULL, @t18, @t18),
(19, 'SEED000019', 1, 3, 4, 1, 'mock', 'MOCKSEED000019', NULL, NULL, '005', NULL, '张三', '13800000001', NULL, NULL, 39.00, 2.00, 0.00, 41.00, NULL, 1, NULL, DATE_ADD(@t19, INTERVAL 1 MINUTE), DATE_ADD(@t19, INTERVAL 2 MINUTE), DATE_ADD(@t19, INTERVAL 20 MINUTE), NULL, NULL, @t19, @t19),
(20, 'SEED000020', 2, 1, 1, 0, NULL, NULL, 1, 'A01', NULL, NULL, NULL, '13800000002', NULL, NULL, 36.00, 0.00, 0.00, 36.00, NULL, 1, NULL, NULL, NULL, NULL, NULL, NULL, @t20, @t20);

INSERT INTO order_detail (id, order_id, dish_id, setmeal_id, name, image, flavor, unit_price, number, total_price) VALUES
(101, 1,  1,  NULL, '招牌红烧肉',   '/seed/dish-01.png',    NULL,            48.00, 1, 48.00),
(102, 1,  12, NULL, '米饭',         '/seed/dish-12.png',    NULL,             2.00, 2,  4.00),
(103, 2,  3,  NULL, '宫保鸡丁',     '/seed/dish-03.png',    '微辣',          32.00, 1, 32.00),
(104, 2,  9,  NULL, '扬州炒饭',     '/seed/dish-09.png',    NULL,            20.00, 1, 20.00),
(105, 3,  10, NULL, '牛肉拉面',     '/seed/dish-10.png',    '微辣,标准',     26.00, 2, 52.00),
(106, 4,  NULL, 3,  '家庭聚餐套餐', '/seed/setmeal-03.png', NULL,           168.00, 1, 168.00),
(107, 4,  22, NULL, '冰镇可乐',     '/seed/dish-22.png',    NULL,             6.00, 4, 24.00),
(108, 5,  NULL, 2,  '双人欢乐套餐', '/seed/setmeal-02.png', NULL,            88.00, 1, 88.00),
(109, 6,  2,  NULL, '剁椒鱼头',     '/seed/dish-02.png',    '中辣',          68.00, 1, 68.00),
(110, 6,  7,  NULL, '青椒土豆丝',   '/seed/dish-07.png',    '微辣',          16.00, 1, 16.00),
(111, 6,  12, NULL, '米饭',         '/seed/dish-12.png',    NULL,             2.00, 3,  6.00),
(112, 7,  NULL, 1,  '单人超值套餐', '/seed/setmeal-01.png', NULL,            39.00, 1, 39.00),
(113, 8,  6,  NULL, '麻婆豆腐',     '/seed/dish-06.png',    '中辣,不要香菜', 22.00, 1, 22.00),
(114, 8,  5,  NULL, '鱼香肉丝',     '/seed/dish-05.png',    '微辣',          28.00, 1, 28.00),
(115, 8,  12, NULL, '米饭',         '/seed/dish-12.png',    NULL,             2.00, 2,  4.00),
(116, 9,  4,  NULL, '糖醋里脊',     '/seed/dish-04.png',    NULL,            36.00, 1, 36.00),
(117, 9,  8,  NULL, '番茄炒蛋',     '/seed/dish-08.png',    NULL,            18.00, 1, 18.00),
(118, 9,  12, NULL, '米饭',         '/seed/dish-12.png',    NULL,             2.00, 2,  4.00),
(119, 10, 19, NULL, '蒜香鸡翅',     '/seed/dish-19.png',    NULL,            26.00, 1, 26.00),
(120, 10, 21, NULL, '柠檬红茶',     '/seed/dish-21.png',    '加冰,少糖',     10.00, 2, 20.00),
(121, 11, 11, NULL, '葱油拌面',     '/seed/dish-11.png',    NULL,            14.00, 1, 14.00),
(122, 11, 20, NULL, '鲜榨橙汁',     '/seed/dish-20.png',    '加冰',          15.00, 1, 15.00),
(123, 12, 15, NULL, '玉米排骨汤',   '/seed/dish-15.png',    NULL,            38.00, 1, 38.00),
(124, 12, 1,  NULL, '招牌红烧肉',   '/seed/dish-01.png',    NULL,            48.00, 1, 48.00),
(125, 12, 16, NULL, '拍黄瓜',       '/seed/dish-16.png',    '不要蒜',        10.00, 1, 10.00),
(126, 12, 12, NULL, '米饭',         '/seed/dish-12.png',    NULL,             2.00, 4,  8.00),
(127, 13, 8,  NULL, '番茄炒蛋',     '/seed/dish-08.png',    NULL,            18.00, 1, 18.00),
(128, 13, 9,  NULL, '扬州炒饭',     '/seed/dish-09.png',    NULL,            20.00, 1, 20.00),
(129, 14, 3,  NULL, '宫保鸡丁',     '/seed/dish-03.png',    '不辣',          32.00, 1, 32.00),
(130, 14, 12, NULL, '米饭',         '/seed/dish-12.png',    NULL,             2.00, 1,  2.00),
(131, 15, NULL, 2,  '双人欢乐套餐', '/seed/setmeal-02.png', NULL,            88.00, 1, 88.00),
(132, 16, 12, NULL, '米饭',         '/seed/dish-12.png',    NULL,             2.00, 1,  2.00),
(133, 16, 22, NULL, '冰镇可乐',     '/seed/dish-22.png',    NULL,             6.00, 1,  6.00),
(134, 17, 1,  NULL, '招牌红烧肉',   '/seed/dish-01.png',    NULL,            48.00, 1, 48.00),
(135, 17, 6,  NULL, '麻婆豆腐',     '/seed/dish-06.png',    '中辣',          22.00, 1, 22.00),
(136, 17, 12, NULL, '米饭',         '/seed/dish-12.png',    NULL,             2.00, 2,  4.00),
(137, 18, 10, NULL, '牛肉拉面',     '/seed/dish-10.png',    '微辣,加量',     26.00, 1, 26.00),
(138, 18, 21, NULL, '柠檬红茶',     '/seed/dish-21.png',    '加冰,少糖',     10.00, 1, 10.00),
(139, 19, NULL, 1,  '单人超值套餐', '/seed/setmeal-01.png', NULL,            39.00, 1, 39.00),
(140, 20, 4,  NULL, '糖醋里脊',     '/seed/dish-04.png',    NULL,            36.00, 1, 36.00);

-- 今日已分配 5 个取餐号
INSERT INTO daily_seq (seq_date, seq) VALUES (CURDATE(), 5);
