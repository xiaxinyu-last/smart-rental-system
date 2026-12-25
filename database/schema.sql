-- =============================================================
-- 基于SpringBoot和Vue的智慧租车系统  数据库初始化脚本
-- 数据库: rental_system
-- 数据库引擎: MySQL 8.4 LTS
-- 说明: 共 10 张核心表（7 张业务表 + 3 张 AI 表）
-- 适配: MySQL 8.4 / InnoDB / utf8mb4
-- =============================================================


SET NAMES utf8mb4;
CREATE DATABASE IF NOT EXISTS rental_system CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE rental_system;
SET FOREIGN_KEY_CHECKS = 0;

-- -------------------------------------------------------------
-- 1. 系统用户表（业务表）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(100) NOT NULL,          -- 登录名
    password    VARCHAR(200) NOT NULL,          -- BCrypt 加密密码
    nickname    VARCHAR(100) NULL,              -- 昵称
    phone       VARCHAR(40)  NULL,              -- 手机号
    role        VARCHAR(40)  NOT NULL,          -- USER / ADMIN / SERVICE
    avatar      VARCHAR(510) NULL,              -- 头像
    status      TINYINT       NOT NULL DEFAULT 1,-- 1 启用 / 0 禁用
    deleted     TINYINT       NOT NULL DEFAULT 0,-- 逻辑删除
    create_time DATETIME NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE UNIQUE INDEX ux_sys_user_username ON sys_user(username);

-- -------------------------------------------------------------
-- 2. 车辆分类表（业务表）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS car_category;
CREATE TABLE car_category (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(510) NULL,
    daily_price DECIMAL(10,2) NULL,
    deleted     TINYINT       NOT NULL DEFAULT 0,
    create_time DATETIME NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- -------------------------------------------------------------
-- 3. 门店表（业务表）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS store;
CREATE TABLE store (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(200) NOT NULL,
    address     VARCHAR(510) NULL,
    city        VARCHAR(100) NULL,
    phone       VARCHAR(40)  NULL,
    deleted     TINYINT       NOT NULL DEFAULT 0,
    create_time DATETIME NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- -------------------------------------------------------------
-- 4. 车辆表（业务表）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS car;
CREATE TABLE car (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    category_id BIGINT        NOT NULL,          -- 外键 -> car_category.id
    store_id    BIGINT        NULL,              -- 外键 -> store.id
    name        VARCHAR(200) NOT NULL,
    brand       VARCHAR(100) NULL,
    plate_no    VARCHAR(40)  NULL,
    seats       INT           NULL,
    gearbox     VARCHAR(40)  NULL,
    fuel_type   VARCHAR(40)  NULL,
    color       VARCHAR(40)  NULL,
    daily_price DECIMAL(10,2) NULL,
    deposit     DECIMAL(10,2) NULL,
    status      VARCHAR(40)  NOT NULL DEFAULT '可租',  -- 可租/维修中/已下架
    image       VARCHAR(510) NULL,
    description LONGTEXT NULL,
    deleted     TINYINT       NOT NULL DEFAULT 0,
    create_time DATETIME NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_car_category FOREIGN KEY (category_id) REFERENCES car_category(id),
    CONSTRAINT fk_car_store    FOREIGN KEY (store_id)    REFERENCES store(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- -------------------------------------------------------------
-- 5. 租车订单表（业务表）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS rental_order;
CREATE TABLE rental_order (
    id           BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    order_no     VARCHAR(100) NOT NULL,
    user_id      BIGINT        NOT NULL,          -- 外键 -> sys_user.id
    car_id       BIGINT        NOT NULL,          -- 外键 -> car.id
    start_date   DATE          NOT NULL,
    end_date     DATE          NOT NULL,
    days         INT           NOT NULL DEFAULT 1,
    total_amount DECIMAL(10,2) NOT NULL DEFAULT 0,
    status       VARCHAR(40)  NOT NULL DEFAULT '待确认', -- 待确认/已确认/进行中/已完成/已取消
    deleted      TINYINT       NOT NULL DEFAULT 0,
    create_time  DATETIME NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_order_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_order_car  FOREIGN KEY (car_id)  REFERENCES car(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- -------------------------------------------------------------
-- 6. 租车合同表（业务表）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS contract;
CREATE TABLE contract (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    contract_no VARCHAR(100) NOT NULL,
    order_id    BIGINT        NOT NULL,          -- 外键 -> rental_order.id
    user_id     BIGINT        NOT NULL,          -- 外键 -> sys_user.id
    car_id      BIGINT        NOT NULL,          -- 外键 -> car.id
    content     LONGTEXT NULL,
    status      VARCHAR(40)  NOT NULL DEFAULT '已签署',  -- 已签署/已作废
    sign_time   DATETIME      NULL,
    deleted     TINYINT       NOT NULL DEFAULT 0,
    create_time DATETIME NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_contract_order FOREIGN KEY (order_id) REFERENCES rental_order(id),
    CONSTRAINT fk_contract_user  FOREIGN KEY (user_id)  REFERENCES sys_user(id),
    CONSTRAINT fk_contract_car   FOREIGN KEY (car_id)   REFERENCES car(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- -------------------------------------------------------------
-- 7. 用户评价表（业务表）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS review;
CREATE TABLE review (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT        NOT NULL,          -- 外键 -> sys_user.id
    car_id      BIGINT        NOT NULL,          -- 外键 -> car.id
    order_id    BIGINT        NULL,              -- 外键 -> rental_order.id
    rating      INT           NOT NULL DEFAULT 5,
    content     VARCHAR(1000) NULL,
    deleted     TINYINT       NOT NULL DEFAULT 0,
    create_time DATETIME NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_review_user  FOREIGN KEY (user_id)  REFERENCES sys_user(id),
    CONSTRAINT fk_review_car   FOREIGN KEY (car_id)   REFERENCES car(id),
    CONSTRAINT fk_review_order FOREIGN KEY (order_id) REFERENCES rental_order(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- -------------------------------------------------------------
-- 8. 知识库条目表（AI 表）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS kb_entry;
CREATE TABLE kb_entry (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    category    VARCHAR(100) NOT NULL,          -- 车型推荐/证件/价格/流程 等
    question    VARCHAR(510) NOT NULL,
    answer      LONGTEXT NOT NULL,
    keywords    VARCHAR(510) NULL,
    deleted     TINYINT       NOT NULL DEFAULT 0,
    create_time DATETIME NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- -------------------------------------------------------------
-- 9. 智能客服会话表（AI 表）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS chat_session;
CREATE TABLE chat_session (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    session_no  VARCHAR(100) NOT NULL,
    user_id     BIGINT        NULL,              -- 外键 -> sys_user.id
    title       VARCHAR(200) NULL,
    status      VARCHAR(40)  NOT NULL DEFAULT '进行中',
    deleted     TINYINT       NOT NULL DEFAULT 0,
    create_time DATETIME NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_chat_session_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- -------------------------------------------------------------
-- 10. 会话消息表（AI 表）
-- -------------------------------------------------------------
DROP TABLE IF EXISTS chat_message;
CREATE TABLE chat_message (
    id          BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    session_id  BIGINT        NOT NULL,          -- 外键 -> chat_session.id
    role        VARCHAR(40)  NOT NULL,          -- user / assistant
    intent      VARCHAR(100) NULL,
    content     LONGTEXT NOT NULL,
    deleted     TINYINT       NOT NULL DEFAULT 0,
    create_time DATETIME NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_chat_message_session FOREIGN KEY (session_id) REFERENCES chat_session(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

SET FOREIGN_KEY_CHECKS = 1;
