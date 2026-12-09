USE movie_ticketing;
GO

SET NOCOUNT ON;
SET XACT_ABORT ON;

BEGIN TRANSACTION;

INSERT INTO dbo.menu_item (provider_id, item_name, price) VALUES
    (N'FP001', N'Popcorn (large)', 12.64),
    (N'FP001', N'Popcorn (medium)', 10.91),
    (N'FP001', N'Fountain drink (large)', 8.61),
    (N'FP001', N'Nachos with cheese', 9.53),
    (N'FP001', N'Hot dog', 8.04),
    (N'FP001', N'Pretzel bites', 9.76),
    (N'FP001', N'Boxed candy', 6.31),
    (N'FP001', N'Bottled water', 5.74),
    (N'FP011', N'Popcorn (large)', 12.64),
    (N'FP011', N'Popcorn (medium)', 10.91),
    (N'FP011', N'Fountain drink (large)', 8.61),
    (N'FP011', N'Nachos with cheese', 9.53),
    (N'FP011', N'Hot dog', 8.04),
    (N'FP011', N'Pretzel bites', 9.76),
    (N'FP011', N'Boxed candy', 6.31),
    (N'FP011', N'Bottled water', 5.74),
    (N'FP021', N'Popcorn', 6.90),
    (N'FP021', N'Soda', 4.02),
    (N'FP021', N'Candy', 4.60),
    (N'FP021', N'Draft beer', 9.20),
    (N'FP021', N'Coffee', 3.45),
    (N'FP022', N'Margherita pizza', 18.40),
    (N'FP022', N'Burger with fries', 19.55),
    (N'FP022', N'Chicken tenders', 16.10),
    (N'FP022', N'Truffle fries', 10.35),
    (N'FP022', N'Caesar salad', 13.80),
    (N'FP022', N'Milkshake', 10.92),
    (N'FP022', N'Draft beer', 10.35),
    (N'FP027', N'Popcorn (large)', 12.64),
    (N'FP027', N'Popcorn (medium)', 10.91),
    (N'FP027', N'Fountain drink (large)', 8.61),
    (N'FP027', N'Nachos with cheese', 9.53),
    (N'FP027', N'Hot dog', 8.04),
    (N'FP027', N'Pretzel bites', 9.76),
    (N'FP027', N'Boxed candy', 6.31),
    (N'FP027', N'Bottled water', 5.74),
    (N'FP028', N'Popcorn (souvenir bucket)', 17.24),
    (N'FP028', N'Popcorn (medium)', 10.34),
    (N'FP028', N'Fountain drink', 7.46),
    (N'FP028', N'Mickey pretzel', 9.19),
    (N'FP028', N'Bottled water', 5.16),
    (N'FP040', N'Picnic basket for two', 51.75),
    (N'FP040', N'Popcorn', 8.05),
    (N'FP040', N'Lemonade', 5.75),
    (N'FP040', N'Cheese plate', 20.70),
    (N'FP040', N'S''mores kit', 11.50),
    (N'FP040', N'Bottle of rose', 43.70),
    (N'FP043', N'Popcorn bucket', 10.35),
    (N'FP043', N'Cheeseburger', 9.77),
    (N'FP043', N'Hot dog', 5.75),
    (N'FP043', N'Chili cheese fries', 8.62),
    (N'FP043', N'Nachos', 7.47),
    (N'FP043', N'Soda', 4.02),
    (N'FP043', N'Funnel cake', 6.90);

COMMIT TRANSACTION;
GO
