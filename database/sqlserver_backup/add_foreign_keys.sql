-- =============================================================
-- 为现有 rental_system 库补充外键约束（表间关系）
-- =============================================================
USE rental_system;
GO

-- car -> car_category
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name='fk_car_category')
    ALTER TABLE dbo.car ADD CONSTRAINT fk_car_category FOREIGN KEY (category_id) REFERENCES dbo.car_category(id);
GO

-- car -> store
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name='fk_car_store')
    ALTER TABLE dbo.car ADD CONSTRAINT fk_car_store FOREIGN KEY (store_id) REFERENCES dbo.store(id);
GO

-- rental_order -> sys_user
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name='fk_order_user')
    ALTER TABLE dbo.rental_order ADD CONSTRAINT fk_order_user FOREIGN KEY (user_id) REFERENCES dbo.sys_user(id);
GO

-- rental_order -> car
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name='fk_order_car')
    ALTER TABLE dbo.rental_order ADD CONSTRAINT fk_order_car FOREIGN KEY (car_id) REFERENCES dbo.car(id);
GO

-- contract -> rental_order
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name='fk_contract_order')
    ALTER TABLE dbo.contract ADD CONSTRAINT fk_contract_order FOREIGN KEY (order_id) REFERENCES dbo.rental_order(id);
GO

-- contract -> sys_user
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name='fk_contract_user')
    ALTER TABLE dbo.contract ADD CONSTRAINT fk_contract_user FOREIGN KEY (user_id) REFERENCES dbo.sys_user(id);
GO

-- contract -> car
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name='fk_contract_car')
    ALTER TABLE dbo.contract ADD CONSTRAINT fk_contract_car FOREIGN KEY (car_id) REFERENCES dbo.car(id);
GO

-- review -> sys_user
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name='fk_review_user')
    ALTER TABLE dbo.review ADD CONSTRAINT fk_review_user FOREIGN KEY (user_id) REFERENCES dbo.sys_user(id);
GO

-- review -> car
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name='fk_review_car')
    ALTER TABLE dbo.review ADD CONSTRAINT fk_review_car FOREIGN KEY (car_id) REFERENCES dbo.car(id);
GO

-- review -> rental_order
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name='fk_review_order')
    ALTER TABLE dbo.review ADD CONSTRAINT fk_review_order FOREIGN KEY (order_id) REFERENCES dbo.rental_order(id);
GO

-- chat_session -> sys_user
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name='fk_chat_session_user')
    ALTER TABLE dbo.chat_session ADD CONSTRAINT fk_chat_session_user FOREIGN KEY (user_id) REFERENCES dbo.sys_user(id);
GO

-- chat_message -> chat_session
IF NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name='fk_chat_message_session')
    ALTER TABLE dbo.chat_message ADD CONSTRAINT fk_chat_message_session FOREIGN KEY (session_id) REFERENCES dbo.chat_session(id);
GO

PRINT 'Foreign keys added successfully.';
GO
