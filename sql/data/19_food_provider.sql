USE movie_ticketing;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;

BEGIN TRANSACTION;

INSERT INTO dbo.food_provider (provider_id, fulfillment_type, display_name, location) VALUES
    (N'FP001', 'CONCESSION', N'AMC Boston Common 19 Concessions', N'Main lobby concession counter'),
    (N'FP011', 'CONCESSION', N'Apple Cinemas Cambridge Concessions', N'Main lobby concession counter'),
    (N'FP021', 'CONCESSION', N'Alamo Drafthouse Brooklyn Concession Stand', N'Lobby bar'),
    (N'FP022', 'DELIVERY', N'Alamo Drafthouse Brooklyn In-Seat Dining', N''),
    (N'FP027', 'CONCESSION', N'TCL Chinese Theatres Concessions', N'Main lobby concession counter'),
    (N'FP028', 'CONCESSION', N'El Capitan Theatre Concessions', N'Concession counter on the ground floor'),
    (N'FP040', 'DELIVERY', N'Cinespia at Hollywood Forever Food Delivery', N''),
    (N'FP043', 'CONCESSION', N'Paramount Drive-In Snack Bar', N'Snack bar next to the projection booth');

COMMIT TRANSACTION;
GO
