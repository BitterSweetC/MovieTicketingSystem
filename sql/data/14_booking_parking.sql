USE movie_ticketing;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;

BEGIN TRANSACTION;

INSERT INTO dbo.booking_parking (booking_id, space_id, unit_price) VALUES
    (N'BK-6be5e303-d68f-5aa6-be07-af8bfc6f3fa7', N'A082-C08', 30.00),
    (N'BK-069cdb44-69ce-5f29-be8a-a69c245474a4', N'A082-C09', 30.00),
    (N'BK-060a7181-3162-547a-8583-5fb37c22dfcf', N'A081-D02', 30.00),
    (N'BK-060a7181-3162-547a-8583-5fb37c22dfcf', N'A081-D03', 30.00),
    (N'BK-3c01c556-aecd-58e7-aedb-d0bf67dbde02', N'A081-D02', 30.00),
    (N'BK-b116d340-a1c7-55c2-ab56-463e28a6207a', N'A082-A01', 30.00),
    (N'BK-7172c287-f56a-571a-9cd8-883f5fd6be16', N'A081-C02', 30.00),
    (N'BK-7172c287-f56a-571a-9cd8-883f5fd6be16', N'A081-C03', 30.00),
    (N'BK-34e02133-3511-5dd1-845b-97c97f70bc29', N'A082-B07', 30.00),
    (N'BK-34e02133-3511-5dd1-845b-97c97f70bc29', N'A082-B08', 30.00),
    (N'BK-00a5e122-78a5-5ee7-a93e-d4c1c486f476', N'A082-A07', 30.00),
    (N'BK-52b72066-f8c8-5efe-a7da-eb281a995dd3', N'A082-A10', 30.00);

COMMIT TRANSACTION;
GO
