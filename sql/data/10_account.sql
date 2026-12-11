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
    (N'A003', N'C003', N'omar.miller', '7cDTgq3RGpoEhePDV3GEUXriLEmVtUHLnXmPE78xYsw=', 'pB3zLQe3OWu7ThnmXObXiQ==', DATEADD(MINUTE, -554400, @now)),
    (N'A004', N'C004', N'miles.park', 'YDQRyHa25W+TcJENBn3vcElhUg45CO4LsYLeD6e6Fs0=', 'csNoTFIvLWB7siGIhWhDgw==', DATEADD(MINUTE, -1248480, @now)),
    (N'A005', N'C005', N'isabella.anderson', 'zo5mAPoR7QBQXvZSvhOkud3TMiSc7WRa9HmTRHFwHUQ=', '3kSgwHNo7znVlyfKpqs9YQ==', DATEADD(MINUTE, -1026720, @now)),
    (N'A006', N'C006', N'isaac.martin', '2bBHvmacl1TO2naQ78sLTd2UY602oTOiAVMVJPb9934=', 'wvCKzPkZbDz10fZuKDmoBA==', DATEADD(MINUTE, -944640, @now)),
    (N'A007', N'C007', N'isaac.silva', 'MLkTYk0YcLoH8IaGea9qfPpqJNCLAchtml3bxXtvXAw=', 'CDU50FctPSErcmI9zzMm9A==', DATEADD(MINUTE, -577440, @now)),
    (N'A008', N'C008', N'jackson.clark', 'Xw2gMByaUdhZSfG9iN4QWO6LTivDZCFXuU1mI3byfWA=', 'MYc0ogPvdjn0+qvHGhiHWw==', DATEADD(MINUTE, -730080, @now)),
    (N'A009', N'C009', N'olivia.park', 'MON6qace2+LY61GhZiOD/T37dpdGpP00N9HS8a5IMqI=', 'dCFNpV/4W8dlxFgxLVOzXA==', DATEADD(MINUTE, -745920, @now)),
    (N'A010', N'C010', N'kenji.ramirez', 'oxFslhsSY5ytAAlC6cxngnEZZ0HBOP0JxbG8+JilMvA=', '9AdESu0q7FZz3HklZeBR4Q==', DATEADD(MINUTE, -1097280, @now)),
    (N'A011', N'C011', N'yuna.singh', '7+Gs/9KLPYeU2ThMsF3J2fCfpZQWhq3ERTJvRy4BwqM=', 'IfJkfSTZoXS2ULeYW/tjmQ==', DATEADD(MINUTE, -1127520, @now)),
    (N'A012', N'C012', N'lucia.martinez', 'koEB7kTBWTZjfAae3Zz9hQkC+JIWOimlsXbnZCmBKBA=', 'BmL52RjxidZ95GpiIlwLIQ==', DATEADD(MINUTE, -836640, @now)),
    (N'A013', N'C013', N'luna.haddad', 'PPZj5SHAxGYqLi9xQLQYQ1gUfrZA9Lz+V2pq927A120=', 'BYL0zy8jaFyj/aPVUjUEew==', DATEADD(MINUTE, -154080, @now)),
    (N'A014', N'C014', N'maya.costa', 'l5Py5TMfn9mijlKZQcMqBDUOKCbOR4HCskurUphSOOc=', 'Er2bDBL/rMZ+r12XishQng==', DATEADD(MINUTE, -362880, @now)),
    (N'A015', N'C015', N'asher.singh', 'vJLOyRFtyNRLp5RrLZ/tVgUwQXX7Dj9WgO7zjCXSfqI=', 'MwdMcyd2pbMMpQINgkgqNA==', DATEADD(MINUTE, -1239840, @now)),
    (N'A016', N'C016', N'fatima.rossi', 'Csv3FSOJnloHMdTi+9h3AOHS9wx0I/T8yy0WN7so5wo=', 'dxVukd2VfJzHJ+CxtQBnDA==', DATEADD(MINUTE, -632160, @now)),
    (N'A017', N'C017', N'noah.cohen', '/o2+zvxDTOCVywg+Mbhl/aijvItLozQqTIKw08WaOmA=', 'PrCO1ToZ+MuK/NpzeyvwwQ==', DATEADD(MINUTE, -616320, @now)),
    (N'A018', N'C018', N'elijah.okafor', 'TfOZXnLxbEtMRIZcgeZGOAdoXYeMO/rrJYrSi9O9tSI=', 'f21+jKH944YEiOD1XLCDJQ==', DATEADD(MINUTE, -325440, @now)),
    (N'A019', N'C019', N'leo.lee', 'U3RoHQpX+BhlF28BidulN57AQqoeDs6GJG6ZBUgzoR8=', 'AnxWKT0cBRCOqbzPNIIttg==', DATEADD(MINUTE, -977760, @now)),
    (N'A020', N'C020', N'grace.young', '/q8+yxXlDTjtRKbxQ0+dsc+28DFD1cDVsvu0eqUZfWo=', 'XJgMjH1TxjLNzC1+L/bZxA==', DATEADD(MINUTE, -1130400, @now)),
    (N'A021', N'C021', N'priya.haddad', '74KV5W5lGIH1ZKerVSQq3QGUvrLlNfncyc7CeIjqjfQ=', 'utkFSQTIA4RqwB0T8DV/CA==', DATEADD(MINUTE, -924480, @now)),
    (N'A022', N'C022', N'elijah.lewis', 'LcIrZ4uZJXbHUWoS4uQM+Y6fobExe/Me+P1SvomQFDE=', 'hl7TvCyzS3JClRlfseQ9ew==', DATEADD(MINUTE, -129600, @now)),
    (N'A023', N'C023', N'wei.novak', 'tK1aa4rVclQRXNn2XPXruySCsZwkHcaqQeDIB4w0lEs=', 'KephlSgs2iqexz/I4oa5kA==', DATEADD(MINUTE, -724320, @now)),
    (N'A024', N'C024', N'valentina.brown', '1rqAQ07+9/ypiJDepTmM+g6THP4K/Nx7yZCKC2LeACY=', 'yqXGQpe9uxKnT4FIZrJNIA==', DATEADD(MINUTE, -331200, @now)),
    (N'A025', N'C025', N'chloe.young', '2K/thSAxgWvw6O0Z8JpMiC9u/L8tOjMIcsIUbIfS7+M=', 'zOL9sNeDwqXAv1HYAOnzXQ==', DATEADD(MINUTE, -30240, @now)),
    (N'A026', N'C026', N'lucas.brown', 'kq5eTOqVxAyF+EhYGJWv4Aq8AfTX8YarTbi1jG+U60s=', 'pSiC+dmksM7EB58dAcq3Fg==', DATEADD(MINUTE, -332640, @now)),
    (N'A027', N'C027', N'leo.anderson', 'SkBgrmU6WLfi+At9f2AfUKNHFxrC7BUQWCWyC+iuBWU=', 'J3H37d43ZwjSkeMdXdsKmg==', DATEADD(MINUTE, -529920, @now)),
    (N'A028', N'C028', N'julian.robinson', '8unmmi3SlSVgmor4T1FxUOgN8fCHCFNDfPDTVU/lkKQ=', 'lr8tAP5lJ/Rb8E28wiiUmw==', DATEADD(MINUTE, -1055520, @now)),
    (N'A029', N'C029', N'nora.ramirez', 'Mu2rEVPjEse/8WvYYoYqkVHCK0GgcFI9duO+JKB4iWI=', 'XGrUQzs0Gd/AyIVRejmeeg==', DATEADD(MINUTE, -756000, @now)),
    (N'A030', N'C030', N'amelia.kim', 'buYef8WR0COpf4aalA+PTjF9xQ5DQ33O9hFfugKEWcA=', 'fB9BY7KhUM/vRyOGDZIFgQ==', DATEADD(MINUTE, -720000, @now)),
    (N'A031', N'C031', N'julian.nguyen', 'ZaSU3uwrY7CeQ4uMd1tuswoqZGB7Gl8Y1UqUX3U11HY=', '2Uwt9cvXAODezjWWzvew3w==', DATEADD(MINUTE, -468000, @now)),
    (N'A032', N'C032', N'caleb.martinez', 'R1wDdwlkCIkAcgvK5SX7mOEbA7xpIm0fyPvLxVn5sk4=', '9+0GROQI+hORieT+ely1Tw==', DATEADD(MINUTE, -756000, @now));

COMMIT TRANSACTION;
GO
