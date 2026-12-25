-- =============================================================
-- 车辆浏览扩充：24 款车型 + 详细车辆介绍 + 本地车辆图片
-- 说明：
--   1. 更新原有 8 辆车的介绍/图片/颜色；
--   2. 新增 16 款热门车型（id 9~24）；
--   3. 图片位于 frontend/public/cars/car_<id>.jpg，image 字段存 /cars/car_<id>.jpg
--   4. 本脚本可重复执行（按 id 判断是否已存在）。
-- =============================================================
USE rental_system;
GO

-- ---------- 1. 更新原有 8 辆车 ----------
UPDATE dbo.car SET image = N'/cars/car_1.jpg', color = N'白色', description = N'经济实用的国民家轿，1.5L自动挡动力平顺，百公里油耗约6L，用车成本低。车内空间宽裕，后排座椅可放倒，后备箱能装下2-3个行李箱。标配倒车雷达、倒车影像、ESP车身稳定系统和蓝牙互联，适合城市通勤、周末短途及预算有限的家庭出行。' WHERE id = 1;
UPDATE dbo.car SET image = N'/cars/car_2.jpg', color = N'白色', description = N'全球畅销的经典家用轿车，以省心耐用著称。1.8L双擎自动挡动力轻快，百公里油耗低至4.5L左右，保养便宜。内饰简洁实用，后排空间充足，后备箱规整，配备车道偏离预警、自适应巡航等主动安全配置，是日常代步、情侣出游和家庭用车的可靠之选。' WHERE id = 2;
UPDATE dbo.car SET image = N'/cars/car_3.jpg', color = N'深蓝', description = N'紧凑型SUV标杆，1.5T涡轮增压发动机动力充沛，CVT变速箱平顺省油。车内空间利用率高，后排腿部空间宽敞，座椅放倒后后备箱容积大幅扩展。配备全景天窗、倒车影像、Honda SENSING安全超感系统，适合家庭出游、自驾露营与城市通勤。' WHERE id = 3;
UPDATE dbo.car SET image = N'/cars/car_4.jpg', color = N'黑色', description = N'七座大空间中型SUV，2.0T涡轮增压动力平顺有力，8AT变速箱兼顾油耗与驾驶质感。2+3+2三排座椅布局，无论是大家庭出行还是多人结伴自驾都游刃有余。标配丰田TSS智行安全套件、倒车影像、三区空调，长途巡航舒适安稳，是多人出行的首选车型。' WHERE id = 4;
UPDATE dbo.car SET image = N'/cars/car_5.jpg', color = N'棕色', description = N'商务MPV标杆，2.0T+9AT动力组合平顺静谧，二排独立座椅带腿托和加热功能。7座宽大座舱配双侧电动滑门，商务接待、接送机、团队出行都体面舒适。隔音出色，后备箱能容纳多件行李，标配倒车影像、定速巡航、双区自动空调，是商务接待与家庭多娃出行的全能之选。' WHERE id = 5;
UPDATE dbo.car SET image = N'/cars/car_6.jpg', color = N'蓝色', description = N'豪华中大型轿车，2.0T高功率发动机搭配8AT变速箱，后驱布局操控稳健扎实，零百加速约7秒。内饰大面积真皮与木纹装饰，iDrive智能座舱、氛围灯、大尺寸双联屏科技感十足。后排空间宽敞，隔音优异，商务接待、重要场合用车与长途自驾都能彰显格调。' WHERE id = 6;
UPDATE dbo.car SET image = N'/cars/car_7.jpg', color = N'蓝色', description = N'纯电智能轿车，CLTC续航约600km，后驱版零百加速约6秒。极简内饰配合15.4英寸中控屏，基础辅助驾驶功能让长途更轻松。支持超级快充，充电15分钟可补能约250km，日常代步每公里成本低至1毛钱，适合喜爱科技感的年轻用户与城市通勤族。' WHERE id = 7;
UPDATE dbo.car SET image = N'/cars/car_8.jpg', color = N'红色', description = N'国产旗舰纯电轿车，搭载刀片电池与高效电驱系统，CLTC续航最高可达715km，快充30分钟即可从30%充至80%。车内空间宽敞，配旋转大屏、丹拿音响、Nappa真皮座椅与L2级辅助驾驶，NVH静谧表现优秀，适合追求舒适与长续航的商务及家庭用户。' WHERE id = 8;
GO

-- ---------- 2. 新增 16 款车型 ----------
SET IDENTITY_INSERT dbo.car ON;

IF NOT EXISTS (SELECT 1 FROM dbo.car WHERE id = 9)
INSERT INTO dbo.car (id, category_id, store_id, name, brand, plate_no, seats, gearbox, fuel_type, color, daily_price, deposit, status, image, description)
VALUES (9, 1, 1, N'日产轩逸', N'日产', N'闽D·K2468', 5, N'自动挡', N'燃油', N'白色', 125.00, 2000.00, N'可租', N'/cars/car_9.jpg', N'销量常青的舒适家轿，1.6L自然吸气发动机动力平顺，百公里综合油耗约5-6L，用车成本极低。座椅柔软宽大，后排空间是同级标杆，被称为“移动沙发”。配备倒车影像、自动空调、蓝牙互联等实用配置，适合城市通勤、家用代步和预算有限的租车用户。');

IF NOT EXISTS (SELECT 1 FROM dbo.car WHERE id = 10)
INSERT INTO dbo.car (id, category_id, store_id, name, brand, plate_no, seats, gearbox, fuel_type, color, daily_price, deposit, status, image, description)
VALUES (10, 1, 2, N'本田思域', N'本田', N'闽D·L3579', 5, N'自动挡', N'燃油', N'白色', 149.00, 2500.00, N'可租', N'/cars/car_10.jpg', N'运动型紧凑级轿车，1.5T涡轮增压发动机动力响应积极，CVT变速箱换挡平顺，操控灵活精准。溜背式外观年轻动感，内饰运动氛围浓厚，后排空间够用。标配倒车影像、车道保持、自适应巡航，适合追求驾驶乐趣的年轻人、情侣及小家庭出游。');

IF NOT EXISTS (SELECT 1 FROM dbo.car WHERE id = 11)
INSERT INTO dbo.car (id, category_id, store_id, name, brand, plate_no, seats, gearbox, fuel_type, color, daily_price, deposit, status, image, description)
VALUES (11, 1, 3, N'大众速腾', N'大众', N'闽D·M4680', 5, N'自动挡', N'燃油', N'白色', 145.00, 2000.00, N'可租', N'/cars/car_11.jpg', N'A+级德系轿车，1.4T涡轮增压+7速双离合动力充沛，高速行驶稳健扎实，百公里油耗约6L。车身尺寸领先同级，后排腿部空间宽敞，后备箱容积达553L。配备全景天窗、倒车影像、LED大灯，质感与实用性兼顾，适合长途自驾及家用出行。');

IF NOT EXISTS (SELECT 1 FROM dbo.car WHERE id = 12)
INSERT INTO dbo.car (id, category_id, store_id, name, brand, plate_no, seats, gearbox, fuel_type, color, daily_price, deposit, status, image, description)
VALUES (12, 1, 1, N'吉利星瑞', N'吉利', N'闽D·N5791', 5, N'自动挡', N'燃油', N'蓝色', 139.00, 2000.00, N'可租', N'/cars/car_12.jpg', N'国产A+级品质轿车，2.0T发动机动力强劲（190马力），CMA平台带来扎实的底盘质感。内饰用料厚道，配大尺寸中控屏、全景天窗与L2级辅助驾驶，空间表现接近B级车。适合追求高性价比、看重配置与舒适性的家庭用户。');

IF NOT EXISTS (SELECT 1 FROM dbo.car WHERE id = 13)
INSERT INTO dbo.car (id, category_id, store_id, name, brand, plate_no, seats, gearbox, fuel_type, color, daily_price, deposit, status, image, description)
VALUES (13, 2, 2, N'丰田RAV4荣放', N'丰田', N'闽D·P6802', 5, N'自动挡', N'燃油', N'银色', 298.00, 3000.00, N'可租', N'/cars/car_13.jpg', N'城市SUV常青树，2.0L自然吸气发动机配CVT变速箱，动力平顺经济，百公里油耗约6.5L。部分版本带四驱系统，可应对轻度非铺装路面。车内空间灵活，后排与后备箱容积充裕，标配TSS智行安全系统、自动驻车、倒车影像，适合家庭出游、近郊露营及自驾游。');

IF NOT EXISTS (SELECT 1 FROM dbo.car WHERE id = 14)
INSERT INTO dbo.car (id, category_id, store_id, name, brand, plate_no, seats, gearbox, fuel_type, color, daily_price, deposit, status, image, description)
VALUES (14, 2, 3, N'大众途观L', N'大众', N'闽D·Q7913', 5, N'自动挡', N'燃油', N'白色', 328.00, 4000.00, N'可租', N'/cars/car_14.jpg', N'德系中型SUV，2.0T涡轮增压发动机动力浑厚，7速双离合换挡迅速，高速稳定性出色。轴距加长带来宽敞的后排腿部空间，全景天窗、三区空调、电动尾门、倒车影像一应俱全。适合三口之家、周末自驾以及长途旅行。');

IF NOT EXISTS (SELECT 1 FROM dbo.car WHERE id = 15)
INSERT INTO dbo.car (id, category_id, store_id, name, brand, plate_no, seats, gearbox, fuel_type, color, daily_price, deposit, status, image, description)
VALUES (15, 2, 2, N'哈弗H6', N'哈弗', N'闽D·R8024', 5, N'自动挡', N'燃油', N'白色', 198.00, 2000.00, N'可租', N'/cars/car_15.jpg', N'国产SUV销量冠军，1.5T/2.0T动力可选，自动挡平顺好开。车身方正大气，空间宽敞，后排座椅放倒后可获得超大储物空间，配全景影像、定速巡航、全景天窗等丰富配置。性价比突出，适合预算有限又想要大空间的家庭自驾。');

IF NOT EXISTS (SELECT 1 FROM dbo.car WHERE id = 16)
INSERT INTO dbo.car (id, category_id, store_id, name, brand, plate_no, seats, gearbox, fuel_type, color, daily_price, deposit, status, image, description)
VALUES (16, 2, 3, N'奔驰GLC', N'奔驰', N'闽D·S9135', 5, N'自动挡', N'燃油', N'灰色', 598.00, 8000.00, N'可租', N'/cars/car_16.jpg', N'豪华中型SUV，2.0T+9AT动力组合搭配4MATIC四驱系统，行驶质感高级，隔音出色。内饰采用双联屏+圆形出风口的经典设计，柏林之声音响、全景天窗、氛围灯、电动尾门等豪华配置齐全。空间宽裕，适合高端商务接待、家庭出游及轻奢自驾。');

IF NOT EXISTS (SELECT 1 FROM dbo.car WHERE id = 17)
INSERT INTO dbo.car (id, category_id, store_id, name, brand, plate_no, seats, gearbox, fuel_type, color, daily_price, deposit, status, image, description)
VALUES (17, 3, 1, N'丰田赛那', N'丰田', N'闽D·T0246', 7, N'自动挡', N'燃油', N'银色', 580.00, 6000.00, N'可租', N'/cars/car_17.jpg', N'大七座旗舰MPV，2.5L混动系统百公里油耗仅约6L，兼顾强劲动力与超低油耗。2+2+3座椅布局，第二排独立航空座椅配电动腿托，双侧电动滑门与多层隔音玻璃带来头等舱般的体验。后备箱空间充裕，适合大家庭出行、商务接待与长途旅行。');

IF NOT EXISTS (SELECT 1 FROM dbo.car WHERE id = 18)
INSERT INTO dbo.car (id, category_id, store_id, name, brand, plate_no, seats, gearbox, fuel_type, color, daily_price, deposit, status, image, description)
VALUES (18, 3, 2, N'本田奥德赛', N'本田', N'闽D·U1357', 7, N'自动挡', N'燃油', N'黑色', 398.00, 4000.00, N'可租', N'/cars/car_18.jpg', N'经典七座家用MPV，2.0L混动系统平顺静谧，油耗约6L/100km。第二排独立座椅可前后滑动，第三排可完全收纳进地板，空间魔术师名副其实。电动侧滑门、倒车影像、自动空调等配置实用，适合多口之家、周末亲子游及机场接送。');

IF NOT EXISTS (SELECT 1 FROM dbo.car WHERE id = 19)
INSERT INTO dbo.car (id, category_id, store_id, name, brand, plate_no, seats, gearbox, fuel_type, color, daily_price, deposit, status, image, description)
VALUES (19, 4, 3, N'奔驰E级', N'奔驰', N'闽D·V2468', 5, N'自动挡', N'燃油', N'黑色', 780.00, 8000.00, N'可租', N'/cars/car_19.jpg', N'豪华行政级轿车，内饰豪华大气，双联屏设计+64色氛围灯营造高级感。2.0T发动机配9AT变速箱，动力从容平顺，底盘舒适滤震出色。后排空间宽裕，标配主动刹车、全景影像、柏林之声音响。商务接待、婚庆用车及重要场合出行倍有面子。');

IF NOT EXISTS (SELECT 1 FROM dbo.car WHERE id = 20)
INSERT INTO dbo.car (id, category_id, store_id, name, brand, plate_no, seats, gearbox, fuel_type, color, daily_price, deposit, status, image, description)
VALUES (20, 4, 1, N'奥迪A6L', N'奥迪', N'闽D·W3579', 5, N'自动挡', N'燃油', N'灰色', 720.00, 8000.00, N'可租', N'/cars/car_20.jpg', N'豪华中大型轿车，2.0T发动机匹配7速双离合，quattro四驱系统带来稳健操控。内饰采用三屏设计，科技感十足；矩阵式LED大灯、全景天窗、B&O音响等配置齐全。车长超5米，后排腿部空间充裕，是商务接待、行政用车的标杆之选。');

IF NOT EXISTS (SELECT 1 FROM dbo.car WHERE id = 21)
INSERT INTO dbo.car (id, category_id, store_id, name, brand, plate_no, seats, gearbox, fuel_type, color, daily_price, deposit, status, image, description)
VALUES (21, 5, 2, N'特斯拉Model Y', N'特斯拉', N'闽D·X4680', 5, N'自动挡', N'新能源', N'白色', 188.00, 3000.00, N'可租', N'/cars/car_21.jpg', N'纯电中型SUV，CLTC续航约660km，后驱版零百加速约6.9秒。后备箱+前备箱总储物空间达2158L，座椅放倒后可当“露营大床”。15英寸中控屏集成全部功能，支持OTA升级与超级快充，空间大、加速快、使用成本低，适合家庭出行和自驾游。');

IF NOT EXISTS (SELECT 1 FROM dbo.car WHERE id = 22)
INSERT INTO dbo.car (id, category_id, store_id, name, brand, plate_no, seats, gearbox, fuel_type, color, daily_price, deposit, status, image, description)
VALUES (22, 5, 3, N'理想L7', N'理想', N'闽D·Y5791', 5, N'自动挡', N'新能源', N'深绿', 398.00, 5000.00, N'可租', N'/cars/car_22.jpg', N'增程式电动中大型SUV，纯电续航约210km、综合续航超1300km，可油可电无里程焦虑。二排配备“皇后座”与冷暖冰箱，大尺寸双联屏+后排娱乐屏，适合带娃家庭及长途自驾。智能驾驶辅助功能完备，空间与舒适性表现同级领先。');

IF NOT EXISTS (SELECT 1 FROM dbo.car WHERE id = 23)
INSERT INTO dbo.car (id, category_id, store_id, name, brand, plate_no, seats, gearbox, fuel_type, color, daily_price, deposit, status, image, description)
VALUES (23, 5, 1, N'比亚迪秦PLUS EV', N'比亚迪', N'闽D·Z6802', 5, N'自动挡', N'新能源', N'银色', 118.00, 2000.00, N'可租', N'/cars/car_23.jpg', N'经济型纯电轿车，CLTC续航510km，百公里电耗约12度，日常通勤成本极低。刀片电池安全可靠，快充30%-80%约30分钟。车内空间宽敞，配可旋转中控大屏、倒车影像、蓝牙互联，是日常代步及预算型租车用户的热门选择。');

IF NOT EXISTS (SELECT 1 FROM dbo.car WHERE id = 24)
INSERT INTO dbo.car (id, category_id, store_id, name, brand, plate_no, seats, gearbox, fuel_type, color, daily_price, deposit, status, image, description)
VALUES (24, 5, 2, N'问界M7', N'问界', N'闽D·A9753', 5, N'自动挡', N'新能源', N'黑色', 328.00, 4000.00, N'可租', N'/cars/car_24.jpg', N'中大型智能新能源SUV，增程/纯电可选，综合续航超1000km。鸿蒙智能座舱流畅易用，15.6英寸中控屏+华为音响，部分版本配备零重力座椅与高阶智能驾驶。车内空间宽敞，五座/六座可选，适合家庭出游、商务接待与长距离自驾。');

SET IDENTITY_INSERT dbo.car OFF;
GO

PRINT 'Cars enriched: 24 models with images and descriptions.';
GO

UPDATE dbo.car SET gearbox = N'自动' WHERE gearbox = N'自动挡';
GO
