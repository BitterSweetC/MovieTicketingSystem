/*
 * 16_service.sql: 6 rows for table service.
 * The extra services the cinemas offer.
 */

USE movie_ticketing;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;

BEGIN TRANSACTION;

INSERT INTO dbo.service (service_id, display_name, description, eligibility_type, is_once_per_ticket) VALUES
    (N'SV001', N'First Class Service', N'A host brings a welcome kit (blanket, pillow) and one free drink to your seat.', 'SEAT_SERVICE', 1),
    (N'SV002', N'Seat Delivery', N'Food from the concession stand brought to your seat at normal prices.', 'SEAT_SERVICE', 0),
    (N'SV003', N'Call Attendant', N'Staff come to your seat for a refill, cleanup or help.', 'SEAT_SERVICE', 0),
    (N'SV004', N'Free Cancellation', N'Cancel a paid booking before the show and get the full price back.', 'MEMBERSHIP_SERVICE', 0),
    (N'SV005', N'Member Food Discount', N'5% off every food order.', 'MEMBERSHIP_SERVICE', 0),
    (N'SV006', N'Early Booking', N'Book selected shows 24 hours before other customers.', 'MEMBERSHIP_SERVICE', 0);

COMMIT TRANSACTION;
GO
