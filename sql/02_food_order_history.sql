USE movie_ticketing;
GO

SET XACT_ABORT ON;
BEGIN TRANSACTION;
DECLARE @lock_result int;
EXEC @lock_result = sys.sp_getapplock
    @Resource = N'movie_ticketing.food_order_history',
    @LockMode = 'Exclusive',
    @LockOwner = 'Transaction',
    @LockTimeout = 10000;
IF @lock_result < 0
    THROW 50001, 'Could not lock the food order history migration.', 1;

IF OBJECT_ID(N'dbo.food_order_history', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.food_order_history (
        food_order_id bigint IDENTITY(1,1) PRIMARY KEY,
        booking_id nvarchar(40) NOT NULL REFERENCES dbo.booking(booking_id),
        items nvarchar(max) NOT NULL,
        total_amount decimal(19,2) NOT NULL,
        fulfillment nvarchar(400) NOT NULL,
        payment_reference nvarchar(60) NOT NULL
    );
    CREATE INDEX ix_food_order_history_booking ON dbo.food_order_history(booking_id, food_order_id);
END;
IF COL_LENGTH(N'dbo.food_order_history', N'preferred_discount') IS NULL
    ALTER TABLE dbo.food_order_history ADD preferred_discount decimal(19,2) NULL;

-- Set when the booking is cancelled and the food is refunded.
IF COL_LENGTH(N'dbo.food_order_history', N'refund_reference') IS NULL
    ALTER TABLE dbo.food_order_history ADD refund_reference nvarchar(60) NULL;

IF COL_LENGTH(N'dbo.booking', N'purchase_member_level') IS NULL
    ALTER TABLE dbo.booking ADD purchase_member_level tinyint NULL;

COMMIT TRANSACTION;
GO
