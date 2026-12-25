-- =============================================================
-- 为旧库补充外键约束（MySQL 8.4）
-- 说明：schema.sql 新建数据库时已包含全部外键；仅在旧库缺少外键时手工执行以下语句。
-- MySQL 的 ALTER TABLE 不支持 IF NOT EXISTS 形式的 ADD CONSTRAINT，请先核对
-- information_schema.TABLE_CONSTRAINTS 中是否已存在同名约束后再执行。
-- =============================================================
USE rental_system;
SET NAMES utf8mb4;

-- car -> car_category
ALTER TABLE car ADD CONSTRAINT fk_car_category FOREIGN KEY (category_id) REFERENCES car_category(id);
-- car -> store
ALTER TABLE car ADD CONSTRAINT fk_car_store FOREIGN KEY (store_id) REFERENCES store(id);
-- rental_order -> sys_user
ALTER TABLE rental_order ADD CONSTRAINT fk_order_user FOREIGN KEY (user_id) REFERENCES sys_user(id);
-- rental_order -> car
ALTER TABLE rental_order ADD CONSTRAINT fk_order_car FOREIGN KEY (car_id) REFERENCES car(id);
-- contract -> rental_order
ALTER TABLE contract ADD CONSTRAINT fk_contract_order FOREIGN KEY (order_id) REFERENCES rental_order(id);
-- contract -> sys_user
ALTER TABLE contract ADD CONSTRAINT fk_contract_user FOREIGN KEY (user_id) REFERENCES sys_user(id);
-- contract -> car
ALTER TABLE contract ADD CONSTRAINT fk_contract_car FOREIGN KEY (car_id) REFERENCES car(id);
-- review -> sys_user
ALTER TABLE review ADD CONSTRAINT fk_review_user FOREIGN KEY (user_id) REFERENCES sys_user(id);
-- review -> car
ALTER TABLE review ADD CONSTRAINT fk_review_car FOREIGN KEY (car_id) REFERENCES car(id);
-- review -> rental_order
ALTER TABLE review ADD CONSTRAINT fk_review_order FOREIGN KEY (order_id) REFERENCES rental_order(id);
-- chat_session -> sys_user
ALTER TABLE chat_session ADD CONSTRAINT fk_chat_session_user FOREIGN KEY (user_id) REFERENCES sys_user(id);
-- chat_message -> chat_session
ALTER TABLE chat_message ADD CONSTRAINT fk_chat_message_session FOREIGN KEY (session_id) REFERENCES chat_session(id);
