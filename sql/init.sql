-- ============================================================
-- 秒杀系统 数据库初始化脚本
-- 使用方法：mysql -u root -p123456 --default-character-set=utf8mb4 < sql/init.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS seckill DEFAULT CHARACTER SET utf8mb4;
USE seckill;

-- ---------------------------------------------
-- 用户表
-- ---------------------------------------------
CREATE TABLE IF NOT EXISTS t_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(50) NOT NULL,
  password VARCHAR(100) NOT NULL COMMENT 'BCrypt 加密后的密码',
  phone VARCHAR(20) DEFAULT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ---------------------------------------------
-- 商品表
-- ---------------------------------------------
CREATE TABLE IF NOT EXISTS t_product (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL,
  price DECIMAL(10,2) NOT NULL,
  stock INT NOT NULL DEFAULT 0,
  img VARCHAR(255) DEFAULT NULL,
  status TINYINT NOT NULL DEFAULT 1 COMMENT '1上架 0下架',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

-- ---------------------------------------------
-- 秒杀活动表
-- ---------------------------------------------
CREATE TABLE IF NOT EXISTS t_seckill_product (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  product_id BIGINT NOT NULL,
  seckill_price DECIMAL(10,2) NOT NULL,
  stock INT NOT NULL DEFAULT 0,
  start_time DATETIME NOT NULL,
  end_time DATETIME NOT NULL,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_time (start_time, end_time),
  KEY idx_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='秒杀活动表';

-- ---------------------------------------------
-- 秒杀订单表
-- uk_user_seckill 是防重复下单的最后一道防线
-- ---------------------------------------------
CREATE TABLE IF NOT EXISTS t_seckill_order (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_no VARCHAR(64) NOT NULL,
  user_id BIGINT NOT NULL,
  seckill_id BIGINT NOT NULL,
  status TINYINT NOT NULL DEFAULT 0 COMMENT '0待支付 1已支付 2已取消',
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_order_no (order_no),
  UNIQUE KEY uk_user_seckill (user_id, seckill_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='秒杀订单表';

-- ---------------------------------------------
-- 订单表
-- ---------------------------------------------
CREATE TABLE IF NOT EXISTS t_order (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_no VARCHAR(64) NOT NULL,
  user_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  amount DECIMAL(10,2) NOT NULL,
  status TINYINT NOT NULL DEFAULT 0,
  create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_order_no (order_no),
  KEY idx_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- ---------------------------------------------
-- 测试数据
-- ---------------------------------------------
INSERT INTO t_product (name, price, stock, status) VALUES
('iPhone 16', 5999.00, 100, 1),
('华为 Mate 70', 5499.00, 50, 1),
('小米 15', 3999.00, 200, 1),
('AirPods Pro', 1899.00, 300, 1),
('iPad Air', 4799.00, 80, 1);

INSERT INTO t_seckill_product (product_id, seckill_price, stock, start_time, end_time) VALUES
(1, 4999.00, 10, '2026-12-01 00:00:00', '2027-12-31 23:59:59');
