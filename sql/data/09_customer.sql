/*
 * 09_customer.sql: 100 rows for table customer.
 * Customers. The people are made up and the e-mail domains are reserved example domains.
 * member_level 1 = preferred customer who paid the 40.00 upgrade.
 */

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
    (N'C003', N'Aisha Silva', N'aisha.silva@example.com', 1, DATEADD(MINUTE, -221760, @now), N'PAY-UPG-149B0DFB1B'),
    (N'C004', N'Mateo Okafor', N'mateo.okafor@example.org', 1, DATEADD(MINUTE, -80640, @now), N'PAY-UPG-B1FC5B3359'),
    (N'C005', N'Sophia Harris', N'sophia.harris@example.net', 1, DATEADD(MINUTE, -36000, @now), N'PAY-UPG-98A347A6B3'),
    (N'C006', N'Caleb Murphy', N'caleb.murphy@example.com', 1, DATEADD(MINUTE, -112320, @now), N'PAY-UPG-AAB14D1181'),
    (N'C007', N'Mateo Anderson', N'mateo.anderson@example.org', 0, NULL, N''),
    (N'C008', N'Omar Miller', N'omar.miller@example.net', 0, NULL, N''),
    (N'C009', N'Luna Silva', N'luna.silva@example.com', 0, NULL, N''),
    (N'C010', N'Santiago Walker', N'santiago.walker@example.org', 0, NULL, N''),
    (N'C011', N'Grace Singh', N'grace.singh@example.net', 1, DATEADD(MINUTE, -105120, @now), N'PAY-UPG-621A73AD5B'),
    (N'C012', N'Luna Schmidt', N'luna.schmidt@example.com', 0, NULL, N''),
    (N'C013', N'Fatima Sanchez', N'fatima.sanchez@example.org', 0, NULL, N''),
    (N'C014', N'Samuel Walker', N'samuel.walker@example.net', 1, DATEADD(MINUTE, -237600, @now), N'PAY-UPG-BC680A8349'),
    (N'C015', N'Miles Park', N'miles.park@example.com', 1, DATEADD(MINUTE, -637920, @now), N'PAY-UPG-C5B77DACB2'),
    (N'C016', N'Daniel Murphy', N'daniel.murphy@example.org', 0, NULL, N''),
    (N'C017', N'Chloe Mensah', N'chloe.mensah@example.net', 0, NULL, N''),
    (N'C018', N'Elijah Wang', N'elijah.wang@example.com', 0, NULL, N''),
    (N'C019', N'Elijah Gonzalez', N'elijah.gonzalez@example.org', 0, NULL, N''),
    (N'C020', N'Daniel Lee', N'daniel.lee@example.net', 1, DATEADD(MINUTE, -443520, @now), N'PAY-UPG-D6B2882C03'),
    (N'C021', N'Isabella Anderson', N'isabella.anderson@example.com', 1, DATEADD(MINUTE, -1016640, @now), N'PAY-UPG-86398E44F6'),
    (N'C022', N'Zoe Nguyen', N'zoe.nguyen@example.org', 0, NULL, N''),
    (N'C023', N'Grace Johnson', N'grace.johnson@example.net', 0, NULL, N''),
    (N'C024', N'Isaac Martin', N'isaac.martin@example.com', 0, NULL, N''),
    (N'C025', N'Aisha Johnson', N'aisha.johnson@example.org', 1, DATEADD(MINUTE, -423360, @now), N'PAY-UPG-0BB4D53C87'),
    (N'C026', N'Yusuf Young', N'yusuf.young@example.net', 1, DATEADD(MINUTE, -56160, @now), N'PAY-UPG-1FA71376C4'),
    (N'C027', N'Isaac Silva', N'isaac.silva@example.com', 1, DATEADD(MINUTE, -76320, @now), N'PAY-UPG-4F45196282'),
    (N'C028', N'Leo Singh', N'leo.singh@example.org', 0, NULL, N''),
    (N'C029', N'Emma Perez', N'emma.perez@example.net', 1, DATEADD(MINUTE, -741600, @now), N'PAY-UPG-7D04F6BC07'),
    (N'C030', N'Jackson Clark', N'jackson.clark@example.com', 1, DATEADD(MINUTE, -689760, @now), N'PAY-UPG-D3299CD266'),
    (N'C031', N'Camila Cohen', N'camila.cohen@example.org', 0, NULL, N''),
    (N'C032', N'Isaac Lopez', N'isaac.lopez@example.net', 0, NULL, N''),
    (N'C033', N'Olivia Park', N'olivia.park@example.com', 0, NULL, N''),
    (N'C034', N'Benjamin Perez', N'benjamin.perez@example.org', 0, NULL, N''),
    (N'C035', N'Kenji Ramirez', N'kenji.ramirez@example.net', 0, NULL, N''),
    (N'C036', N'Nora Silva', N'nora.silva@example.com', 0, NULL, N''),
    (N'C037', N'Sophia Taylor', N'sophia.taylor@example.org', 0, NULL, N''),
    (N'C038', N'Yuna Singh', N'yuna.singh@example.net', 1, DATEADD(MINUTE, -635040, @now), N'PAY-UPG-E12AE0410E'),
    (N'C039', N'Fatima Williams', N'fatima.williams@example.com', 0, NULL, N''),
    (N'C040', N'Lucia Cohen', N'lucia.cohen@example.org', 0, NULL, N''),
    (N'C041', N'Mateo Silva', N'mateo.silva@example.net', 0, NULL, N''),
    (N'C042', N'Lucia Martinez', N'lucia.martinez@example.com', 0, NULL, N''),
    (N'C043', N'Wei Gonzalez', N'wei.gonzalez@example.org', 0, NULL, N''),
    (N'C044', N'Wei Harris', N'wei.harris@example.net', 0, NULL, N''),
    (N'C045', N'Ava Gonzalez', N'ava.gonzalez@example.com', 0, NULL, N''),
    (N'C046', N'Luna Haddad', N'luna.haddad@example.org', 1, DATEADD(MINUTE, -96480, @now), N'PAY-UPG-D8EB9CC692'),
    (N'C047', N'Maya Costa', N'maya.costa@example.net', 1, DATEADD(MINUTE, -129600, @now), N'PAY-UPG-E45B54CE5C'),
    (N'C048', N'Nadia Martinez', N'nadia.martinez@example.com', 1, DATEADD(MINUTE, -371520, @now), N'PAY-UPG-B0E4319B13'),
    (N'C049', N'Tariq Martinez', N'tariq.martinez@example.org', 0, NULL, N''),
    (N'C050', N'Jackson Gonzalez', N'jackson.gonzalez@example.net', 0, NULL, N''),
    (N'C051', N'Asher Singh', N'asher.singh@example.com', 1, DATEADD(MINUTE, -980640, @now), N'PAY-UPG-2322BD2158'),
    (N'C052', N'Fatima Rossi', N'fatima.rossi@example.org', 1, DATEADD(MINUTE, -400320, @now), N'PAY-UPG-5448FA4931'),
    (N'C053', N'Priya Thomas', N'priya.thomas@example.net', 0, NULL, N''),
    (N'C054', N'Noah Cohen', N'noah.cohen@example.com', 1, DATEADD(MINUTE, -59040, @now), N'PAY-UPG-7D666A0F49'),
    (N'C055', N'Elijah Okafor', N'elijah.okafor@example.org', 0, NULL, N''),
    (N'C056', N'Grace Rodriguez', N'grace.rodriguez@example.net', 1, DATEADD(MINUTE, -1068480, @now), N'PAY-UPG-C3C577B5F2'),
    (N'C057', N'Omar Robinson', N'omar.robinson@example.com', 1, DATEADD(MINUTE, -112320, @now), N'PAY-UPG-CE154D998D'),
    (N'C058', N'Mateo Garcia', N'mateo.garcia@example.org', 1, DATEADD(MINUTE, -318240, @now), N'PAY-UPG-8E9221CCA1'),
    (N'C059', N'Leo Lee', N'leo.lee@example.net', 0, NULL, N''),
    (N'C060', N'Kenji Moore', N'kenji.moore@example.com', 1, DATEADD(MINUTE, -430560, @now), N'PAY-UPG-470BA43193'),
    (N'C061', N'Sofia Walker', N'sofia.walker@example.org', 0, NULL, N''),
    (N'C062', N'Grace Young', N'grace.young@example.net', 1, DATEADD(MINUTE, -626400, @now), N'PAY-UPG-84E681B13B'),
    (N'C063', N'Priya Haddad', N'priya.haddad@example.com', 1, DATEADD(MINUTE, -803520, @now), N'PAY-UPG-60B386B13C'),
    (N'C064', N'Chloe Tanaka', N'chloe.tanaka@example.org', 0, NULL, N''),
    (N'C065', N'Emma Young', N'emma.young@example.net', 1, DATEADD(MINUTE, -17280, @now), N'PAY-UPG-6888C36780'),
    (N'C066', N'Priya Miller', N'priya.miller@example.com', 0, NULL, N''),
    (N'C067', N'Owen Silva', N'owen.silva@example.org', 1, DATEADD(MINUTE, -599040, @now), N'PAY-UPG-54B920DCAD'),
    (N'C068', N'Elijah Lewis', N'elijah.lewis@example.net', 1, DATEADD(MINUTE, -11520, @now), N'PAY-UPG-E14C983E37'),
    (N'C069', N'Wei Novak', N'wei.novak@example.com', 0, NULL, N''),
    (N'C070', N'Elijah Liu', N'elijah.liu@example.org', 0, NULL, N''),
    (N'C071', N'Amelia Costa', N'amelia.costa@example.net', 0, NULL, N''),
    (N'C072', N'Valentina Brown', N'valentina.brown@example.com', 0, NULL, N''),
    (N'C073', N'Chloe Young', N'chloe.young@example.org', 0, NULL, N''),
    (N'C074', N'Fatima Perez', N'fatima.perez@example.net', 0, NULL, N''),
    (N'C075', N'Lucas Brown', N'lucas.brown@example.com', 1, DATEADD(MINUTE, -171360, @now), N'PAY-UPG-4B42097D75'),
    (N'C076', N'Leo Anderson', N'leo.anderson@example.org', 0, NULL, N''),
    (N'C077', N'Emma Anderson', N'emma.anderson@example.net', 0, NULL, N''),
    (N'C078', N'Tariq Schmidt', N'tariq.schmidt@example.com', 0, NULL, N''),
    (N'C079', N'Caleb Cohen', N'caleb.cohen@example.org', 1, DATEADD(MINUTE, -36000, @now), N'PAY-UPG-9C7C240643'),
    (N'C080', N'James Lee', N'james.lee@example.net', 0, NULL, N''),
    (N'C081', N'Miles Liu', N'miles.liu@example.com', 0, NULL, N''),
    (N'C082', N'Zoe Miller', N'zoe.miller@example.org', 1, DATEADD(MINUTE, -239040, @now), N'PAY-UPG-C957C499CE'),
    (N'C083', N'Ruby Garcia', N'ruby.garcia@example.net', 0, NULL, N''),
    (N'C084', N'Valentina Moore', N'valentina.moore@example.com', 0, NULL, N''),
    (N'C085', N'Julian Robinson', N'julian.robinson@example.org', 0, NULL, N''),
    (N'C086', N'Nora Ramirez', N'nora.ramirez@example.net', 0, NULL, N''),
    (N'C087', N'Mei Tanaka', N'mei.tanaka@example.com', 1, DATEADD(MINUTE, -388800, @now), N'PAY-UPG-C54537F5B0'),
    (N'C088', N'Caleb Kim', N'caleb.kim@example.org', 0, NULL, N''),
    (N'C089', N'Evelyn Ramirez', N'evelyn.ramirez@example.net', 0, NULL, N''),
    (N'C090', N'Amelia Kim', N'amelia.kim@example.com', 1, DATEADD(MINUTE, -534240, @now), N'PAY-UPG-6BC33536E0'),
    (N'C091', N'Hana Costa', N'hana.costa@example.org', 0, NULL, N''),
    (N'C092', N'Julian Nguyen', N'julian.nguyen@example.net', 0, NULL, N''),
    (N'C093', N'Valentina Anderson', N'valentina.anderson@example.com', 0, NULL, N''),
    (N'C094', N'Tariq Murphy', N'tariq.murphy@example.org', 0, NULL, N''),
    (N'C095', N'Aisha Wang', N'aisha.wang@example.net', 1, DATEADD(MINUTE, -538560, @now), N'PAY-UPG-EC341FF7D5'),
    (N'C096', N'Camila Wilson', N'camila.wilson@example.com', 0, NULL, N''),
    (N'C097', N'Priya Silva', N'priya.silva@example.org', 0, NULL, N''),
    (N'C098', N'Caleb Martinez', N'caleb.martinez@example.net', 0, NULL, N''),
    (N'C099', N'Wei Wang', N'wei.wang@example.com', 0, NULL, N''),
    (N'C100', N'Maya Rodriguez', N'maya.rodriguez@example.org', 0, NULL, N'');

COMMIT TRANSACTION;
GO
