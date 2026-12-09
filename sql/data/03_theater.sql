USE movie_ticketing;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;

BEGIN TRANSACTION;

INSERT INTO dbo.theater (theater_id, display_name, city, address, venue_type) VALUES
    (N'T001', N'AMC Boston Common 19', N'Boston', N'175 Tremont St, Boston, MA 02111', 'INDOOR'),
    (N'T011', N'Apple Cinemas Cambridge', N'Boston', N'168 Alewife Brook Pkwy, Cambridge, MA 02138', 'INDOOR'),
    (N'T021', N'Alamo Drafthouse Brooklyn', N'New York', N'445 Albee Square W, Brooklyn, NY 11201', 'INDOOR'),
    (N'T025', N'TCL Chinese Theatres', N'Los Angeles', N'6925 Hollywood Blvd, Los Angeles, CA 90028', 'INDOOR'),
    (N'T026', N'El Capitan Theatre', N'Los Angeles', N'6838 Hollywood Blvd, Los Angeles, CA 90028', 'INDOOR'),
    (N'T037', N'Cinespia at Hollywood Forever', N'Los Angeles', N'6000 Santa Monica Blvd, Los Angeles, CA 90038', 'OUTDOOR'),
    (N'T040', N'Paramount Drive-In', N'Los Angeles', N'7770 Rosecrans Ave, Paramount, CA 90723', 'DRIVE_IN');

COMMIT TRANSACTION;
GO
