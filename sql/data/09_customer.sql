USE movie_ticketing;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;

-- Times are relative to when the data is loaded. The loader sets seed_now once, so every file uses the same moment.
DECLARE @now datetime2(0) = COALESCE(CAST(SESSION_CONTEXT(N'seed_now') AS datetime2(0)), CAST(SYSDATETIME() AS datetime2(0)));
DECLARE @today date = CAST(@now AS date);
DECLARE @d datetime2(0) = CAST(@today AS datetime2(0));

BEGIN TRANSACTION;

INSERT INTO dbo.customer (customer_id, full_name, email, member_level, upgraded_at, upgrade_payment_reference) VALUES
    (N'C001', N'Alice Chen', N'alice@example.com', 0, NULL, N''),
    (N'C002', N'Bob Rivera', N'bob@example.com', 1, DATEADD(MINUTE, -43200, @now), N'PAY-DEMO-UPGRADE-001'),
    (N'C003', N'Omar Miller', N'omar.miller@example.net', 0, NULL, N''),
    (N'C004', N'Miles Park', N'miles.park@example.com', 1, DATEADD(MINUTE, -637920, @now), N'PAY-UPG-C5B77DACB2'),
    (N'C005', N'Isabella Anderson', N'isabella.anderson@example.com', 1, DATEADD(MINUTE, -1016640, @now), N'PAY-UPG-86398E44F6'),
    (N'C006', N'Isaac Martin', N'isaac.martin@example.com', 0, NULL, N''),
    (N'C007', N'Isaac Silva', N'isaac.silva@example.com', 1, DATEADD(MINUTE, -76320, @now), N'PAY-UPG-4F45196282'),
    (N'C008', N'Jackson Clark', N'jackson.clark@example.com', 1, DATEADD(MINUTE, -689760, @now), N'PAY-UPG-D3299CD266'),
    (N'C009', N'Olivia Park', N'olivia.park@example.com', 0, NULL, N''),
    (N'C010', N'Kenji Ramirez', N'kenji.ramirez@example.net', 0, NULL, N''),
    (N'C011', N'Yuna Singh', N'yuna.singh@example.net', 1, DATEADD(MINUTE, -635040, @now), N'PAY-UPG-E12AE0410E'),
    (N'C012', N'Lucia Martinez', N'lucia.martinez@example.com', 0, NULL, N''),
    (N'C013', N'Luna Haddad', N'luna.haddad@example.org', 1, DATEADD(MINUTE, -96480, @now), N'PAY-UPG-D8EB9CC692'),
    (N'C014', N'Maya Costa', N'maya.costa@example.net', 1, DATEADD(MINUTE, -129600, @now), N'PAY-UPG-E45B54CE5C'),
    (N'C015', N'Asher Singh', N'asher.singh@example.com', 1, DATEADD(MINUTE, -980640, @now), N'PAY-UPG-2322BD2158'),
    (N'C016', N'Fatima Rossi', N'fatima.rossi@example.org', 1, DATEADD(MINUTE, -400320, @now), N'PAY-UPG-5448FA4931'),
    (N'C017', N'Noah Cohen', N'noah.cohen@example.com', 1, DATEADD(MINUTE, -59040, @now), N'PAY-UPG-7D666A0F49'),
    (N'C018', N'Elijah Okafor', N'elijah.okafor@example.org', 0, NULL, N''),
    (N'C019', N'Leo Lee', N'leo.lee@example.net', 0, NULL, N''),
    (N'C020', N'Grace Young', N'grace.young@example.net', 1, DATEADD(MINUTE, -626400, @now), N'PAY-UPG-84E681B13B'),
    (N'C021', N'Priya Haddad', N'priya.haddad@example.com', 1, DATEADD(MINUTE, -803520, @now), N'PAY-UPG-60B386B13C'),
    (N'C022', N'Elijah Lewis', N'elijah.lewis@example.net', 1, DATEADD(MINUTE, -11520, @now), N'PAY-UPG-E14C983E37'),
    (N'C023', N'Wei Novak', N'wei.novak@example.com', 0, NULL, N''),
    (N'C024', N'Valentina Brown', N'valentina.brown@example.com', 0, NULL, N''),
    (N'C025', N'Chloe Young', N'chloe.young@example.org', 0, NULL, N''),
    (N'C026', N'Lucas Brown', N'lucas.brown@example.com', 1, DATEADD(MINUTE, -171360, @now), N'PAY-UPG-4B42097D75'),
    (N'C027', N'Leo Anderson', N'leo.anderson@example.org', 0, NULL, N''),
    (N'C028', N'Julian Robinson', N'julian.robinson@example.org', 0, NULL, N''),
    (N'C029', N'Nora Ramirez', N'nora.ramirez@example.net', 0, NULL, N''),
    (N'C030', N'Amelia Kim', N'amelia.kim@example.com', 1, DATEADD(MINUTE, -534240, @now), N'PAY-UPG-6BC33536E0'),
    (N'C031', N'Julian Nguyen', N'julian.nguyen@example.net', 0, NULL, N''),
    (N'C032', N'Caleb Martinez', N'caleb.martinez@example.net', 0, NULL, N'');

COMMIT TRANSACTION;
GO
