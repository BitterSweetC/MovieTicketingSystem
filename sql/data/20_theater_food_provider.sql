USE movie_ticketing;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;

BEGIN TRANSACTION;

INSERT INTO dbo.theater_food_provider (theater_id, provider_id) VALUES
    (N'T001', N'FP001'),
    (N'T002', N'FP002'),
    (N'T003', N'FP003'),
    (N'T003', N'FP004'),
    (N'T004', N'FP005'),
    (N'T005', N'FP006'),
    (N'T006', N'FP007'),
    (N'T007', N'FP008');

COMMIT TRANSACTION;
GO
