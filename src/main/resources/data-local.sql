-- 每次啟動都會執行，所以只在資料表是空的時候才寫入；內容對應 V2__seed_data.sql
INSERT INTO service (name, duration_min, price_cents, active)
SELECT * FROM (VALUES ('基礎保養光療', 60, 80000, TRUE), ('手部深層護理', 90, 120000, TRUE), ('光療卸甲', 30, 30000, TRUE))
WHERE NOT EXISTS (SELECT 1 FROM service);

-- 0＝週日，週一公休
INSERT INTO business_hours (weekday, start_time, end_time)
SELECT * FROM (VALUES (0, '10:00', '18:00'), (2, '10:00', '19:00'), (3, '10:00', '19:00'),
                      (4, '10:00', '19:00'), (5, '10:00', '20:00'), (6, '10:00', '20:00'))
WHERE NOT EXISTS (SELECT 1 FROM business_hours);
