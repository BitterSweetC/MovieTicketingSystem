USE movie_ticketing;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;

BEGIN TRANSACTION;

INSERT INTO dbo.service_category (service_id, category) VALUES
    (N'SV001', 'LUXURY'),
    (N'SV002', 'LUXURY'),
    (N'SV003', 'LUXURY');

COMMIT TRANSACTION;
GO
