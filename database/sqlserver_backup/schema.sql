-- =============================================================
-- 基于SpringBoot和Vue的智慧租车系统  数据库初始化脚本
-- 数据库: rental_system
-- 数据库引擎: Microsoft SQL Server 2022
-- 说明: 共 10 张核心表（7 张业务表 + 3 张 AI 表）
-- =============================================================

IF DB_ID('rental_system') IS NULL
BEGIN
    CREATE DATABASE rental_system;
END
GO

USE rental_system;
GO

-- -------------------------------------------------------------
-- 1. 系统用户表（业务表）
-- -------------------------------------------------------------
IF OBJECT_ID('dbo.sys_user','U') IS NOT NULL DROP TABLE dbo.sys_user;
CREATE TABLE dbo.sys_user (
    id          BIGINT IDENTITY(1,1) PRIMARY KEY,
    username    NVARCHAR(100) NOT NULL,          -- 登录名
    password    NVARCHAR(200) NOT NULL,          -- BCrypt 加密密码
    nickname    NVARCHAR(100) NULL,              -- 昵称
    phone       NVARCHAR(40)  NULL,              -- 手机号
    role        NVARCHAR(40)  NOT NULL,          -- USER / ADMIN / SERVICE
    avatar      NVARCHAR(510) NULL,              -- 头像
    status      TINYINT       NOT NULL DEFAULT 1,-- 1 启用 / 0 禁用
    deleted     TINYINT       NOT NULL DEFAULT 0,-- 逻辑删除
    create_time DATETIME      NULL DEFAULT GETDATE()
);
CREATE UNIQUE INDEX ux_sys_user_username ON dbo.sys_user(username);

-- -------------------------------------------------------------
-- 2. 车辆分类表（业务表）
-- -------------------------------------------------------------
IF OBJECT_ID('dbo.car_category','U') IS NOT NULL DROP TABLE dbo.car_category;
CREATE TABLE dbo.car_category (
    id          BIGINT IDENTITY(1,1) PRIMARY KEY,
    name        NVARCHAR(100) NOT NULL,
    description NVARCHAR(510) NULL,
    daily_price DECIMAL(10,2) NULL,
    deleted     TINYINT       NOT NULL DEFAULT 0,
    create_time DATETIME      NULL DEFAULT GETDATE()
);

-- -------------------------------------------------------------
-- 3. 门店表（业务表）
-- -------------------------------------------------------------
IF OBJECT_ID('dbo.store','U') IS NOT NULL DROP TABLE dbo.store;
CREATE TABLE dbo.store (
    id          BIGINT IDENTITY(1,1) PRIMARY KEY,
    name        NVARCHAR(200) NOT NULL,
    address     NVARCHAR(510) NULL,
    city        NVARCHAR(100) NULL,
    phone       NVARCHAR(40)  NULL,
    deleted     TINYINT       NOT NULL DEFAULT 0,
    create_time DATETIME      NULL DEFAULT GETDATE()
);

-- -------------------------------------------------------------
-- 4. 车辆表（业务表）
-- -------------------------------------------------------------
IF OBJECT_ID('dbo.car','U') IS NOT NULL DROP TABLE dbo.car;
CREATE TABLE dbo.car (
    id          BIGINT IDENTITY(1,1) PRIMARY KEY,
    category_id BIGINT        NOT NULL,          -- 外键 -> car_category.id
    store_id    BIGINT        NULL,              -- 外键 -> store.id
    name        NVARCHAR(200) NOT NULL,
    brand       NVARCHAR(100) NULL,
    plate_no    NVARCHAR(40)  NULL,
    seats       INT           NULL,
    gearbox     NVARCHAR(40)  NULL,
    fuel_type   NVARCHAR(40)  NULL,
    color       NVARCHAR(40)  NULL,
    daily_price DECIMAL(10,2) NULL,
    deposit     DECIMAL(10,2) NULL,
    status      NVARCHAR(40)  NOT NULL DEFAULT N'可租',  -- 可租/维修中/已下架
    image       NVARCHAR(510) NULL,
    description NVARCHAR(MAX) NULL,
    deleted     TINYINT       NOT NULL DEFAULT 0,
    create_time DATETIME      NULL DEFAULT GETDATE(),
    CONSTRAINT fk_car_category FOREIGN KEY (category_id) REFERENCES dbo.car_category(id),
    CONSTRAINT fk_car_store    FOREIGN KEY (store_id)    REFERENCES dbo.store(id)
);

-- -------------------------------------------------------------
-- 5. 租车订单表（业务表）
-- -------------------------------------------------------------
IF OBJECT_ID('dbo.rental_order','U') IS NOT NULL DROP TABLE dbo.rental_order;
CREATE TABLE dbo.rental_order (
    id           BIGINT IDENTITY(1,1) PRIMARY KEY,
    order_no     NVARCHAR(100) NOT NULL,
    user_id      BIGINT        NOT NULL,          -- 外键 -> sys_user.id
    car_id       BIGINT        NOT NULL,          -- 外键 -> car.id
    start_date   DATE          NOT NULL,
    end_date     DATE          NOT NULL,
    days         INT           NOT NULL DEFAULT 1,
    total_amount DECIMAL(10,2) NOT NULL DEFAULT 0,
    status       NVARCHAR(40)  NOT NULL DEFAULT N'待确认', -- 待确认/已确认/进行中/已完成/已取消
    deleted      TINYINT       NOT NULL DEFAULT 0,
    create_time  DATETIME      NULL DEFAULT GETDATE(),
    CONSTRAINT fk_order_user FOREIGN KEY (user_id) REFERENCES dbo.sys_user(id),
    CONSTRAINT fk_order_car  FOREIGN KEY (car_id)  REFERENCES dbo.car(id)
);

-- -------------------------------------------------------------
-- 6. 租车合同表（业务表）
-- -------------------------------------------------------------
IF OBJECT_ID('dbo.contract','U') IS NOT NULL DROP TABLE dbo.contract;
CREATE TABLE dbo.contract (
    id          BIGINT IDENTITY(1,1) PRIMARY KEY,
    contract_no NVARCHAR(100) NOT NULL,
    order_id    BIGINT        NOT NULL,          -- 外键 -> rental_order.id
    user_id     BIGINT        NOT NULL,          -- 外键 -> sys_user.id
    car_id      BIGINT        NOT NULL,          -- 外键 -> car.id
    content     NVARCHAR(MAX) NULL,
    status      NVARCHAR(40)  NOT NULL DEFAULT N'已签署',  -- 已签署/已作废
    sign_time   DATETIME      NULL,
    deleted     TINYINT       NOT NULL DEFAULT 0,
    create_time DATETIME      NULL DEFAULT GETDATE(),
    CONSTRAINT fk_contract_order FOREIGN KEY (order_id) REFERENCES dbo.rental_order(id),
    CONSTRAINT fk_contract_user  FOREIGN KEY (user_id)  REFERENCES dbo.sys_user(id),
    CONSTRAINT fk_contract_car   FOREIGN KEY (car_id)   REFERENCES dbo.car(id)
);

-- -------------------------------------------------------------
-- 7. 用户评价表（业务表）
-- -------------------------------------------------------------
IF OBJECT_ID('dbo.review','U') IS NOT NULL DROP TABLE dbo.review;
CREATE TABLE dbo.review (
    id          BIGINT IDENTITY(1,1) PRIMARY KEY,
    user_id     BIGINT        NOT NULL,          -- 外键 -> sys_user.id
    car_id      BIGINT        NOT NULL,          -- 外键 -> car.id
    order_id    BIGINT        NULL,              -- 外键 -> rental_order.id
    rating      INT           NOT NULL DEFAULT 5,
    content     NVARCHAR(1000) NULL,
    deleted     TINYINT       NOT NULL DEFAULT 0,
    create_time DATETIME      NULL DEFAULT GETDATE(),
    CONSTRAINT fk_review_user  FOREIGN KEY (user_id)  REFERENCES dbo.sys_user(id),
    CONSTRAINT fk_review_car   FOREIGN KEY (car_id)   REFERENCES dbo.car(id),
    CONSTRAINT fk_review_order FOREIGN KEY (order_id) REFERENCES dbo.rental_order(id)
);

-- -------------------------------------------------------------
-- 8. 知识库条目表（AI 表）
-- -------------------------------------------------------------
IF OBJECT_ID('dbo.kb_entry','U') IS NOT NULL DROP TABLE dbo.kb_entry;
CREATE TABLE dbo.kb_entry (
    id          BIGINT IDENTITY(1,1) PRIMARY KEY,
    category    NVARCHAR(100) NOT NULL,          -- 车型推荐/证件/价格/流程 等
    question    NVARCHAR(510) NOT NULL,
    answer      NVARCHAR(MAX) NOT NULL,
    keywords    NVARCHAR(510) NULL,
    deleted     TINYINT       NOT NULL DEFAULT 0,
    create_time DATETIME      NULL DEFAULT GETDATE()
);

-- -------------------------------------------------------------
-- 9. 智能客服会话表（AI 表）
-- -------------------------------------------------------------
IF OBJECT_ID('dbo.chat_session','U') IS NOT NULL DROP TABLE dbo.chat_session;
CREATE TABLE dbo.chat_session (
    id          BIGINT IDENTITY(1,1) PRIMARY KEY,
    session_no  NVARCHAR(100) NOT NULL,
    user_id     BIGINT        NULL,              -- 外键 -> sys_user.id
    title       NVARCHAR(200) NULL,
    status      NVARCHAR(40)  NOT NULL DEFAULT N'进行中',
    deleted     TINYINT       NOT NULL DEFAULT 0,
    create_time DATETIME      NULL DEFAULT GETDATE(),
    CONSTRAINT fk_chat_session_user FOREIGN KEY (user_id) REFERENCES dbo.sys_user(id)
);

-- -------------------------------------------------------------
-- 10. 会话消息表（AI 表）
-- -------------------------------------------------------------
IF OBJECT_ID('dbo.chat_message','U') IS NOT NULL DROP TABLE dbo.chat_message;
CREATE TABLE dbo.chat_message (
    id          BIGINT IDENTITY(1,1) PRIMARY KEY,
    session_id  BIGINT        NOT NULL,          -- 外键 -> chat_session.id
    role        NVARCHAR(40)  NOT NULL,          -- user / assistant
    intent      NVARCHAR(100) NULL,
    content     NVARCHAR(MAX) NOT NULL,
    deleted     TINYINT       NOT NULL DEFAULT 0,
    create_time DATETIME      NULL DEFAULT GETDATE(),
    CONSTRAINT fk_chat_message_session FOREIGN KEY (session_id) REFERENCES dbo.chat_session(id)
);
GO
