INSERT INTO service (name, duration_min, price_cents, active) VALUES
    (N'基礎保養光療', 60, 80000, 1),
    (N'手部深層護理', 90, 120000, 1),
    (N'光療卸甲', 30, 30000, 1);

-- weekday: 0=Sun .. 6=Sat; closed on Monday (weekday=1)
INSERT INTO business_hours (weekday, start_time, end_time) VALUES
    (0, '10:00', '18:00'),
    (2, '10:00', '19:00'),
    (3, '10:00', '19:00'),
    (4, '10:00', '19:00'),
    (5, '10:00', '20:00'),
    (6, '10:00', '20:00');

-- test member account, password: Test1234! (bcrypt hash below)
INSERT INTO app_user (email, password_hash, name, phone, created_at) VALUES
    (N'member@example.com', '$2a$10$1grS5qmuBtr8ZTceZAENp.UxSM.9muzQOKt.Et7wxbi65wfASOsSK', N'測試會員', '0912345678', SYSUTCDATETIME());
