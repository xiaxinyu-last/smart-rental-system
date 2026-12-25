-- 修复历史测试数据：此前用管理员账号测试 AI 下单，导致订单/合同的承租方被记为系统管理员(id=1)。
-- 普通用户“普通用户”的 id = 3。将订单 1、2 与合同 1 的承租方更正为普通用户。
USE rental_system;
SET NAMES utf8mb4;
USE rental_system;

UPDATE rental_order SET user_id = 3 WHERE id IN (1, 2) AND user_id = 1;
UPDATE contract SET user_id = 3 WHERE id = 1 AND user_id = 1;

SELECT id, order_no, user_id, status FROM rental_order ORDER BY id;
SELECT id, contract_no, order_id, user_id, status FROM contract ORDER BY id;
