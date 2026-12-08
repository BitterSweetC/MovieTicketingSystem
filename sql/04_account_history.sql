USE movie_ticketing;
GO

IF OBJECT_ID(N'dbo.account_history', N'U') IS NULL
BEGIN
    CREATE TABLE dbo.account_history (
        history_id bigint IDENTITY PRIMARY KEY,
        customer_id nvarchar(40) NOT NULL REFERENCES dbo.customer(customer_id),
        action_description nvarchar(100) NOT NULL,
        changed_at datetime2(0) NOT NULL DEFAULT SYSUTCDATETIME()
    );
END;
GO
