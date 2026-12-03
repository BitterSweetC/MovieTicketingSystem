/*
 * 10_account.sql: 100 rows for table account.
 * Test accounts for this project only, one per customer.
 *   alice / AliceDemo#2026 (BASIC customer), bob / BobDemo#2026 (PREFERRED customer)
 *   every other account: user name = first.last, password Welcome#2026
 * Hashes: PBKDF2WithHmacSHA256, 65536 iterations, 256-bit key, random 16-byte salt, Base64.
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

INSERT INTO dbo.account (account_id, customer_id, user_name, password_hash, password_salt, created_at) VALUES
    (N'A001', N'C001', N'alice', 'cVWYWNYBwr9H7npfyNp0BY9EfHnOygTrCY9T0aP6vqE=', 'c/U9L6+IaZCHyTebBWU/KA==', DATEADD(MINUTE, -86400, @now)),
    (N'A002', N'C002', N'bob', 'yD5AVZjN7G0AxtcQZPc4mz640B8p7WKpefI9ZfXonjk=', '5nQ+4JVFDjrNYg0yNqr8LA==', DATEADD(MINUTE, -86400, @now)),
    (N'A003', N'C003', N'aisha.silva', 'pvMRfYbcpQSMSd/M/rRsAXF3Mlb3Uo1zIh6Gvf7ZUuQ=', 'lAZDmKmBP0sJvfFeKHMe/g==', DATEADD(MINUTE, -943200, @now)),
    (N'A004', N'C004', N'mateo.okafor', 'sS9AQ9mdSa5GxU3KluTSBC3T7QDXF0R2DXwqAhHiVoo=', 'z6GMfDnTnMrInBmXWbnizA==', DATEADD(MINUTE, -591840, @now)),
    (N'A005', N'C005', N'sophia.harris', 'OPAR2ZZqzzebihO2YAukDJz8L/bgonJFTFXtq5tJ448=', 'rS20JA4xHfNv6j/SlvFafQ==', DATEADD(MINUTE, -128160, @now)),
    (N'A006', N'C006', N'caleb.murphy', 'GKEtkpM8ojgWoKiFtiLQbW5vhFWnpg1rIFKhtsJl6fw=', 'MVQDsIiiqD158Uh6g55gJQ==', DATEADD(MINUTE, -178560, @now)),
    (N'A007', N'C007', N'mateo.anderson', '7sMcNP7hBov7+P8XeQFgBHznMNi7AYeAjtW+xrp0g28=', 'v0gjJRPDprWm3VEqkwmuiQ==', DATEADD(MINUTE, -1208160, @now)),
    (N'A008', N'C008', N'omar.miller', '7cDTgq3RGpoEhePDV3GEUXriLEmVtUHLnXmPE78xYsw=', 'pB3zLQe3OWu7ThnmXObXiQ==', DATEADD(MINUTE, -554400, @now)),
    (N'A009', N'C009', N'luna.silva', 'EVV3TzjAjY7yrQ+MWtNm/K+DMvuLXyvUjXPe8l0wQHk=', 'IMf6LnVwhnQEpRnSSzojPA==', DATEADD(MINUTE, -940320, @now)),
    (N'A010', N'C010', N'santiago.walker', 'iR6bjue76yp37cmSN4sWbTJV51syS7SIC0mjIpRCTrQ=', 'LDRTyGiVC9z3Ck2YGuxVNA==', DATEADD(MINUTE, -732960, @now)),
    (N'A011', N'C011', N'grace.singh', 'BCaVjZ9D4K/tTuz39bIcpcDMOgjtQy3waU+To+KUuv4=', 'IgZkgdf6Pe4axoguYkpb9w==', DATEADD(MINUTE, -715680, @now)),
    (N'A012', N'C012', N'luna.schmidt', 'Ddyf26clO/qzkRVQTxeW/D5/yQ+YRwspFrBZqQdjVwY=', '9ySegp+m6HxodXIRuecr2g==', DATEADD(MINUTE, -506880, @now)),
    (N'A013', N'C013', N'fatima.sanchez', 'yH/OZpJ+HPDwb4Hhpz0AyT1UC1bwwybh1E3YQaa72A4=', 'aHcOimM1rDIExUwMnMCPww==', DATEADD(MINUTE, -760320, @now)),
    (N'A014', N'C014', N'samuel.walker', 'sXqZb1YUZajQxFy/eyDbLU3ajHL8FAFHeZk9ejcAZaA=', '7WQF+sMRatuV9HvbRFYsDA==', DATEADD(MINUTE, -433440, @now)),
    (N'A015', N'C015', N'miles.park', 'YDQRyHa25W+TcJENBn3vcElhUg45CO4LsYLeD6e6Fs0=', 'csNoTFIvLWB7siGIhWhDgw==', DATEADD(MINUTE, -1248480, @now)),
    (N'A016', N'C016', N'daniel.murphy', '12eMvBoCWD1QPy76nq0pGEpJH9q098tdCKLcHVlTpaY=', 'vaQe+63vAJnUxE1QneMTNA==', DATEADD(MINUTE, -241920, @now)),
    (N'A017', N'C017', N'chloe.mensah', 'RdJqmyIpwqmmmMHKTkNum6OfarH7avs4yT0zBFCVcJQ=', 'mM6xdg8ylW1dToekFsnxkA==', DATEADD(MINUTE, -933120, @now)),
    (N'A018', N'C018', N'elijah.wang', 'pGTQlgWOuiWpvnITUp9oh3eCN2yIxAT1K5jhDO1JZlg=', 'GHPLSQtnnuilIxOdfBTOoQ==', DATEADD(MINUTE, -462240, @now)),
    (N'A019', N'C019', N'elijah.gonzalez', 'JHykzXu/ku6g81j1ghgwRn0SMNgLsyUMkaYGPZFaEEY=', 'TANIq0hzDt+Tr78pu7tEHQ==', DATEADD(MINUTE, -923040, @now)),
    (N'A020', N'C020', N'daniel.lee', 'y/hkec0l0sgqRzq3nx6G376LedcV2X3v6WKJAmMbKf4=', 'Hb6R+Qi2ISVaTvS2+WDfWg==', DATEADD(MINUTE, -753120, @now)),
    (N'A021', N'C021', N'isabella.anderson', 'zo5mAPoR7QBQXvZSvhOkud3TMiSc7WRa9HmTRHFwHUQ=', '3kSgwHNo7znVlyfKpqs9YQ==', DATEADD(MINUTE, -1026720, @now)),
    (N'A022', N'C022', N'zoe.nguyen', 'S1s9f7aC6Sy58gTj/vUIEYIxXs+YgnGKi6G7rJ5iMFA=', 'a1xL5YhNGvnobtZ2ey6ZLQ==', DATEADD(MINUTE, -656640, @now)),
    (N'A023', N'C023', N'grace.johnson', 'RvCSWNuVVWmRBXzyXpADgVW4qY2N/adMXrl/kXWY25I=', 'XpEV149YSXiUpQHpDv2/cA==', DATEADD(MINUTE, -273600, @now)),
    (N'A024', N'C024', N'isaac.martin', '2bBHvmacl1TO2naQ78sLTd2UY602oTOiAVMVJPb9934=', 'wvCKzPkZbDz10fZuKDmoBA==', DATEADD(MINUTE, -944640, @now)),
    (N'A025', N'C025', N'aisha.johnson', 'OBg9x+7EmpjkyzB6jAY5OV+/J/3vCaDhhtuJJ80ByOc=', 'yxR9cXkK6Dw2A5BOhzQVOw==', DATEADD(MINUTE, -427680, @now)),
    (N'A026', N'C026', N'yusuf.young', '+5pTHqdKt7r75uhwCrgqRVpXJG7son++8jUPu59htCc=', 'XCOBpndm3sKSMat1exxj/w==', DATEADD(MINUTE, -917280, @now)),
    (N'A027', N'C027', N'isaac.silva', 'MLkTYk0YcLoH8IaGea9qfPpqJNCLAchtml3bxXtvXAw=', 'CDU50FctPSErcmI9zzMm9A==', DATEADD(MINUTE, -577440, @now)),
    (N'A028', N'C028', N'leo.singh', 'LRqR3SWbrDcWLNh2VE5aOCTvGBwBMHhtGFy0zXqsllM=', 'fEKB3EB1CFf2tU6iiOIJQg==', DATEADD(MINUTE, -717120, @now)),
    (N'A029', N'C029', N'emma.perez', '1UOZgg2+jUfw+E+XIvKlfKJW3D4s/pV75IGpqAc9/mY=', 'wfV4NCj8TiloCMYVM54Qgg==', DATEADD(MINUTE, -787680, @now)),
    (N'A030', N'C030', N'jackson.clark', 'Xw2gMByaUdhZSfG9iN4QWO6LTivDZCFXuU1mI3byfWA=', 'MYc0ogPvdjn0+qvHGhiHWw==', DATEADD(MINUTE, -730080, @now)),
    (N'A031', N'C031', N'camila.cohen', '23ZRAYGTSPsxjdpWxuFeReO6VpPqruC9La7D8lWB2z0=', 'gHlM/H9fVEbaBQdjNTnIXQ==', DATEADD(MINUTE, -1228320, @now)),
    (N'A032', N'C032', N'isaac.lopez', 'e7JKZ0gfwMurFIjQqEWJEKJ3WmeQI2eTnLBR0KnNBdw=', '+gRaXJtrPzw+4APVrWybpQ==', DATEADD(MINUTE, -702720, @now)),
    (N'A033', N'C033', N'olivia.park', 'MON6qace2+LY61GhZiOD/T37dpdGpP00N9HS8a5IMqI=', 'dCFNpV/4W8dlxFgxLVOzXA==', DATEADD(MINUTE, -745920, @now)),
    (N'A034', N'C034', N'benjamin.perez', 'kwGvjRE//fCP5BGrKawBguQrLNSSOi759HF1VngKj2Q=', 'tAfx3BExnvcYldiWtiWTsA==', DATEADD(MINUTE, -61920, @now)),
    (N'A035', N'C035', N'kenji.ramirez', 'oxFslhsSY5ytAAlC6cxngnEZZ0HBOP0JxbG8+JilMvA=', '9AdESu0q7FZz3HklZeBR4Q==', DATEADD(MINUTE, -1097280, @now)),
    (N'A036', N'C036', N'nora.silva', '4W2tasf3j9Ntqan2YQw1KDCPRhGugB3RmQ0CXoxaRdQ=', '/YCo8OXIjo23TziHGGac6w==', DATEADD(MINUTE, -332640, @now)),
    (N'A037', N'C037', N'sophia.taylor', 'q8kAFEFP8rljWoJbsqSSHHa3M9vfRjkj1+PMqurfe4U=', '39n5VuuLzfM7ipOJs9XZhg==', DATEADD(MINUTE, -528480, @now)),
    (N'A038', N'C038', N'yuna.singh', '7+Gs/9KLPYeU2ThMsF3J2fCfpZQWhq3ERTJvRy4BwqM=', 'IfJkfSTZoXS2ULeYW/tjmQ==', DATEADD(MINUTE, -1127520, @now)),
    (N'A039', N'C039', N'fatima.williams', 'KlgLPtMkalTEtMqrlX4JbRTp6VQm4uKNRDis985i+/w=', 'x2NgPDgULCKMkd+q2GLg5g==', DATEADD(MINUTE, -1156320, @now)),
    (N'A040', N'C040', N'lucia.cohen', 'Wk3Itq/HAJM/KaSMWfDcEf6P2BxtsfBUVFRoTzspyQY=', '3Oho7XQJl5DhgqxX5gOmgQ==', DATEADD(MINUTE, -1002240, @now)),
    (N'A041', N'C041', N'mateo.silva', 'aWg/pKsYgON3LezkSvQRmy0BBjLOcCp5xF58KAwG0V4=', 'yo82PTBe5bfhbWbgpDMr2Q==', DATEADD(MINUTE, -495360, @now)),
    (N'A042', N'C042', N'lucia.martinez', 'koEB7kTBWTZjfAae3Zz9hQkC+JIWOimlsXbnZCmBKBA=', 'BmL52RjxidZ95GpiIlwLIQ==', DATEADD(MINUTE, -836640, @now)),
    (N'A043', N'C043', N'wei.gonzalez', 'dVAneks+DsXyptBNwvNX8GpvsVmrQLQcqmrmIHrc8IY=', 'CY5x0SxYqyl8olU2dVHuEg==', DATEADD(MINUTE, -548640, @now)),
    (N'A044', N'C044', N'wei.harris', 'shCqy5MlHhbqkCQwYmUB5n4d5Aruj33iZdPHFE9saYY=', '/JXEkjs4lDxfIgj4TNBbEA==', DATEADD(MINUTE, -624960, @now)),
    (N'A045', N'C045', N'ava.gonzalez', 'kTPAJHSgPVgYbyCLJnQyWLqK2xRUiwym7PvmRbbSQME=', 'T2K61WXhE9Bmot31PcdRLg==', DATEADD(MINUTE, -514080, @now)),
    (N'A046', N'C046', N'luna.haddad', 'PPZj5SHAxGYqLi9xQLQYQ1gUfrZA9Lz+V2pq927A120=', 'BYL0zy8jaFyj/aPVUjUEew==', DATEADD(MINUTE, -154080, @now)),
    (N'A047', N'C047', N'maya.costa', 'l5Py5TMfn9mijlKZQcMqBDUOKCbOR4HCskurUphSOOc=', 'Er2bDBL/rMZ+r12XishQng==', DATEADD(MINUTE, -362880, @now)),
    (N'A048', N'C048', N'nadia.martinez', 'qfCiS4wCibpuryc/UIwKLrixzNU0kD/1RWWsX4VD/jg=', 'PjsA4C53cGT/AWlrPAPtIg==', DATEADD(MINUTE, -567360, @now)),
    (N'A049', N'C049', N'tariq.martinez', 'TOpqGxQ/oN6HNc1uL4JNo6TkvnFu5P7F1ZUq38ArnrY=', 'SpSB3xG2/3WskXezqcQh0Q==', DATEADD(MINUTE, -636480, @now)),
    (N'A050', N'C050', N'jackson.gonzalez', 'YUhAD1ajRzxRmcblOR7AKwdLTRLc2oGPrBE+r7lfGWY=', 'Q+uBjFCUtP3jxJEUgWFlpQ==', DATEADD(MINUTE, -696960, @now)),
    (N'A051', N'C051', N'asher.singh', 'vJLOyRFtyNRLp5RrLZ/tVgUwQXX7Dj9WgO7zjCXSfqI=', 'MwdMcyd2pbMMpQINgkgqNA==', DATEADD(MINUTE, -1239840, @now)),
    (N'A052', N'C052', N'fatima.rossi', 'Csv3FSOJnloHMdTi+9h3AOHS9wx0I/T8yy0WN7so5wo=', 'dxVukd2VfJzHJ+CxtQBnDA==', DATEADD(MINUTE, -632160, @now)),
    (N'A053', N'C053', N'priya.thomas', 'vvKzpF2loHOCHA1iCUlpNeobStmLGPtvdwJfcALxyv8=', 'DAFZcHpSDrr5Ekt6jMYNRA==', DATEADD(MINUTE, -672480, @now)),
    (N'A054', N'C054', N'noah.cohen', '/o2+zvxDTOCVywg+Mbhl/aijvItLozQqTIKw08WaOmA=', 'PrCO1ToZ+MuK/NpzeyvwwQ==', DATEADD(MINUTE, -616320, @now)),
    (N'A055', N'C055', N'elijah.okafor', 'TfOZXnLxbEtMRIZcgeZGOAdoXYeMO/rrJYrSi9O9tSI=', 'f21+jKH944YEiOD1XLCDJQ==', DATEADD(MINUTE, -325440, @now)),
    (N'A056', N'C056', N'grace.rodriguez', 'UNfhd+68DEpnT2+ihNWBhtygktkpz1az38ZM2c2QOxk=', 'KPH1YWuZUwHV0dCdsol/Eg==', DATEADD(MINUTE, -1127520, @now)),
    (N'A057', N'C057', N'omar.robinson', 'mnhqAf+XTZB2sc4TkF2hJFKG9qcsmWm5ZATvBVRLNc4=', 'JUZ6Zb0q3IWXW72ZgEDtaA==', DATEADD(MINUTE, -309600, @now)),
    (N'A058', N'C058', N'mateo.garcia', 'pvUP1H+cyzv/3jefeNBxfePAuywig6MiLoyY09TEtM4=', 'F5TfLeIW0cBug/h8KSFzaw==', DATEADD(MINUTE, -874080, @now)),
    (N'A059', N'C059', N'leo.lee', 'U3RoHQpX+BhlF28BidulN57AQqoeDs6GJG6ZBUgzoR8=', 'AnxWKT0cBRCOqbzPNIIttg==', DATEADD(MINUTE, -977760, @now)),
    (N'A060', N'C060', N'kenji.moore', 'usZZPpji/nXaSSZPHMDkm2vszLNYRJl2ZR6cHb/nETE=', 'yDatJ/D/h0cxge0tVJakNA==', DATEADD(MINUTE, -732960, @now)),
    (N'A061', N'C061', N'sofia.walker', 'oNchPgWsdWWhI9Hq3qAm60jC0F4dvFoSkxw8BydtV6E=', 'L1ejS/cq7jlsiWPn4BbSTA==', DATEADD(MINUTE, -73440, @now)),
    (N'A062', N'C062', N'grace.young', '/q8+yxXlDTjtRKbxQ0+dsc+28DFD1cDVsvu0eqUZfWo=', 'XJgMjH1TxjLNzC1+L/bZxA==', DATEADD(MINUTE, -1130400, @now)),
    (N'A063', N'C063', N'priya.haddad', '74KV5W5lGIH1ZKerVSQq3QGUvrLlNfncyc7CeIjqjfQ=', 'utkFSQTIA4RqwB0T8DV/CA==', DATEADD(MINUTE, -924480, @now)),
    (N'A064', N'C064', N'chloe.tanaka', 'JYHZDHdwUxIb3s0mviKEq5+qiPFTfrhTJxpBPAv0xyQ=', 'P7SWUNZFWzF/Q8to3oAEQQ==', DATEADD(MINUTE, -1087200, @now)),
    (N'A065', N'C065', N'emma.young', 'jfXP1GxIKmN3BcZvjgHamRrhqpyuBhpA6RbBY/XDic0=', 'WWG6fTrDOUvaY1aukl1DNg==', DATEADD(MINUTE, -63360, @now)),
    (N'A066', N'C066', N'priya.miller', 'FBXojbCRKBUSznnUZr8fLpMmS6EM1v7DpWn3cB0T2kY=', 'wqVY30ZHcLySnJZ0uvnU6Q==', DATEADD(MINUTE, -793440, @now)),
    (N'A067', N'C067', N'owen.silva', 'v0YaPp5xmePEAra35rkG/Q5ovgQxsgdjV03Cj7iRDgM=', 'e9Liq5gJVAAaZyMLNLK/yQ==', DATEADD(MINUTE, -626400, @now)),
    (N'A068', N'C068', N'elijah.lewis', 'LcIrZ4uZJXbHUWoS4uQM+Y6fobExe/Me+P1SvomQFDE=', 'hl7TvCyzS3JClRlfseQ9ew==', DATEADD(MINUTE, -129600, @now)),
    (N'A069', N'C069', N'wei.novak', 'tK1aa4rVclQRXNn2XPXruySCsZwkHcaqQeDIB4w0lEs=', 'KephlSgs2iqexz/I4oa5kA==', DATEADD(MINUTE, -724320, @now)),
    (N'A070', N'C070', N'elijah.liu', '0J/9ARSDUvb3lnL5mUuis5dMSh1end9fNUr/k2BwrQk=', 'N0MKtMzpBxFMY9R8ARU4og==', DATEADD(MINUTE, -1216800, @now)),
    (N'A071', N'C071', N'amelia.costa', 'XDnw3osH2EL3sYNz8+9rnUvUFnzDmMzUSrZ3xL710jw=', 'HjBz8zkO3TABC2N+wKbDog==', DATEADD(MINUTE, -652320, @now)),
    (N'A072', N'C072', N'valentina.brown', '1rqAQ07+9/ypiJDepTmM+g6THP4K/Nx7yZCKC2LeACY=', 'yqXGQpe9uxKnT4FIZrJNIA==', DATEADD(MINUTE, -331200, @now)),
    (N'A073', N'C073', N'chloe.young', '2K/thSAxgWvw6O0Z8JpMiC9u/L8tOjMIcsIUbIfS7+M=', 'zOL9sNeDwqXAv1HYAOnzXQ==', DATEADD(MINUTE, -30240, @now)),
    (N'A074', N'C074', N'fatima.perez', 'HICXSgMfQjljVyh+JUR3fAzOjlKd8r/PJsYM0VNpw8Y=', 'TVFqPovu8lPvkjE31xrPjA==', DATEADD(MINUTE, -100800, @now)),
    (N'A075', N'C075', N'lucas.brown', 'kq5eTOqVxAyF+EhYGJWv4Aq8AfTX8YarTbi1jG+U60s=', 'pSiC+dmksM7EB58dAcq3Fg==', DATEADD(MINUTE, -332640, @now)),
    (N'A076', N'C076', N'leo.anderson', 'SkBgrmU6WLfi+At9f2AfUKNHFxrC7BUQWCWyC+iuBWU=', 'J3H37d43ZwjSkeMdXdsKmg==', DATEADD(MINUTE, -529920, @now)),
    (N'A077', N'C077', N'emma.anderson', 'Rc1Jy8g2UU4ZeA8j06v35EytGwJV55kaV5aKZLC2lSk=', 'b41I3I8u+UB5T3Yh0VnskQ==', DATEADD(MINUTE, -1244160, @now)),
    (N'A078', N'C078', N'tariq.schmidt', 'fh/SLRfEt/xuioGOZWcbGapH5QxFxTRCYQkXA9tXVKk=', '99wn9z1JzUtJgxmtZ4hC4w==', DATEADD(MINUTE, -979200, @now)),
    (N'A079', N'C079', N'caleb.cohen', 'YpyWN5IofFwmSMUbHQ/tCJ/gLMh4+dOII5p7dj3MUwE=', 'jhBRWmV6HgwzLSDfrdXcPw==', DATEADD(MINUTE, -50400, @now)),
    (N'A080', N'C080', N'james.lee', '/2m6eDgREM/pLi0AWXsiw+uBuzR93cFuHAOy0yZSjfc=', 'Gnd8jpn+zNO99bZtf73K2g==', DATEADD(MINUTE, -663840, @now)),
    (N'A081', N'C081', N'miles.liu', '0FVD91M+52+pqold5Gq34nIKnrvPegzBaIx4pXOLWgk=', 'IJikByIrUNEAeuXUp/vhIQ==', DATEADD(MINUTE, -290880, @now)),
    (N'A082', N'C082', N'zoe.miller', 'UuALCByEOprmmXR7bSvj27zxx7PSd8iI2dDUD0nudto=', 'Uf0baqoe6EldPLUBh7iKNQ==', DATEADD(MINUTE, -995040, @now)),
    (N'A083', N'C083', N'ruby.garcia', '7Zo7F86ibMBJnsydliK/7PCJmfan5FR7JQ3x0n3Jh4c=', '53Sk24+U96Ga/mNRrUMYQw==', DATEADD(MINUTE, -100800, @now)),
    (N'A084', N'C084', N'valentina.moore', 'PCqvToPN3jZaZLPeOIRwrTUEzZ/wufUXJOV9ueF/KYs=', '1zE8Zn8D+7hSCMhJmlkk5w==', DATEADD(MINUTE, -1229760, @now)),
    (N'A085', N'C085', N'julian.robinson', '8unmmi3SlSVgmor4T1FxUOgN8fCHCFNDfPDTVU/lkKQ=', 'lr8tAP5lJ/Rb8E28wiiUmw==', DATEADD(MINUTE, -1055520, @now)),
    (N'A086', N'C086', N'nora.ramirez', 'Mu2rEVPjEse/8WvYYoYqkVHCK0GgcFI9duO+JKB4iWI=', 'XGrUQzs0Gd/AyIVRejmeeg==', DATEADD(MINUTE, -756000, @now)),
    (N'A087', N'C087', N'mei.tanaka', 'CqtyugoJOnzpiPO3EIufY3FZCt+jU5tRALAGGPyzJr4=', '+1jzfDjWoRooZzumAV7LwA==', DATEADD(MINUTE, -413280, @now)),
    (N'A088', N'C088', N'caleb.kim', 'XoXanBtAgGiWS/IL8leuWZjbditU7/6dGyaKQa7Nugk=', 'cLZLN94pRvJ+S1jTZlI7fQ==', DATEADD(MINUTE, -552960, @now)),
    (N'A089', N'C089', N'evelyn.ramirez', 'Eykzx8ZVTW5I+yD1PTGeaERB+V/dMZq56TtwSfGDlm0=', 'OfvmeDIQ2Hzj4o+jRMwB9A==', DATEADD(MINUTE, -745920, @now)),
    (N'A090', N'C090', N'amelia.kim', 'buYef8WR0COpf4aalA+PTjF9xQ5DQ33O9hFfugKEWcA=', 'fB9BY7KhUM/vRyOGDZIFgQ==', DATEADD(MINUTE, -720000, @now)),
    (N'A091', N'C091', N'hana.costa', 'MmjnIQY6IOdHA7KkNkHqUtaKcu/5/XOxK+jlF+Ui/MI=', 'D5ORahHDIiBsmN05fIDpHQ==', DATEADD(MINUTE, -825120, @now)),
    (N'A092', N'C092', N'julian.nguyen', 'ZaSU3uwrY7CeQ4uMd1tuswoqZGB7Gl8Y1UqUX3U11HY=', '2Uwt9cvXAODezjWWzvew3w==', DATEADD(MINUTE, -468000, @now)),
    (N'A093', N'C093', N'valentina.anderson', 'uXtdFotOXUPRtkwXoJSsFUedTEHDKiHOjkg/6esHL3c=', 'F4bK2VvuYsccYWlutmr0Zg==', DATEADD(MINUTE, -925920, @now)),
    (N'A094', N'C094', N'tariq.murphy', 'cjigTl+6bB8w4dbwxsToFLNNzfricGF8Wg/pxvJLdgc=', '28PFtwaHd+tv/Xj1xXD9JQ==', DATEADD(MINUTE, -476640, @now)),
    (N'A095', N'C095', N'aisha.wang', '1lPl8YQ90WjAIdfeW20YXm52ds/IXGe9syqRwiXs33Y=', '2q8TvpXdsdknuTNmvyDUVA==', DATEADD(MINUTE, -1152000, @now)),
    (N'A096', N'C096', N'camila.wilson', 'IG6buniNvunY5xvc0Ozn8SoCnz9k3u2JKwjRfPDwdwI=', 'PqKbotw+y/N2usNDxYPyNA==', DATEADD(MINUTE, -552960, @now)),
    (N'A097', N'C097', N'priya.silva', 'sSj+HfNXEh8tY7JjM75s/C0/etogyUa5XHW1bBPm+wU=', 'GcyOz/qZjEnmB3X9DiTU0w==', DATEADD(MINUTE, -1022400, @now)),
    (N'A098', N'C098', N'caleb.martinez', 'R1wDdwlkCIkAcgvK5SX7mOEbA7xpIm0fyPvLxVn5sk4=', '9+0GROQI+hORieT+ely1Tw==', DATEADD(MINUTE, -756000, @now)),
    (N'A099', N'C099', N'wei.wang', 'U88gVpLNWveIDXlJ3BfXP7Jy+/0khIjTh61ORlGOmNk=', 'YWo5HkK47XJgUU+3YEFpRw==', DATEADD(MINUTE, -508320, @now)),
    (N'A100', N'C100', N'maya.rodriguez', 'frwQ2bGjVosSGdjhGoA1EguajNRrNj6A9me/rgN8cuA=', '/L8wiIy7XD1zs6KV8BvPtQ==', DATEADD(MINUTE, -946080, @now));

COMMIT TRANSACTION;
GO
