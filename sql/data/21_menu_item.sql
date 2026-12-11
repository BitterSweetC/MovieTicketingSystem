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
    (N'FP002', N'Popcorn (large)', 12.64),
    (N'FP002', N'Popcorn (medium)', 10.91),
    (N'FP002', N'Fountain drink (large)', 8.61),
    (N'FP002', N'Nachos with cheese', 9.53),
    (N'FP002', N'Hot dog', 8.04),
    (N'FP002', N'Pretzel bites', 9.76),
    (N'FP002', N'Boxed candy', 6.31),
    (N'FP002', N'Bottled water', 5.74),
    (N'FP003', N'Popcorn', 6.90),
    (N'FP003', N'Soda', 4.02),
    (N'FP003', N'Candy', 4.60),
    (N'FP003', N'Draft beer', 9.20),
    (N'FP003', N'Coffee', 3.45),
    (N'FP004', N'Margherita pizza', 18.40),
    (N'FP004', N'Burger with fries', 19.55),
    (N'FP004', N'Chicken tenders', 16.10),
    (N'FP004', N'Truffle fries', 10.35),
    (N'FP004', N'Caesar salad', 13.80),
    (N'FP004', N'Milkshake', 10.92),
    (N'FP004', N'Draft beer', 10.35),
    (N'FP005', N'Popcorn (large)', 12.64),
    (N'FP005', N'Popcorn (medium)', 10.91),
    (N'FP005', N'Fountain drink (large)', 8.61),
    (N'FP005', N'Nachos with cheese', 9.53),
    (N'FP005', N'Hot dog', 8.04),
    (N'FP005', N'Pretzel bites', 9.76),
    (N'FP005', N'Boxed candy', 6.31),
    (N'FP005', N'Bottled water', 5.74),
    (N'FP006', N'Popcorn (souvenir bucket)', 17.24),
    (N'FP006', N'Popcorn (medium)', 10.34),
    (N'FP006', N'Fountain drink', 7.46),
    (N'FP006', N'Mickey pretzel', 9.19),
    (N'FP006', N'Bottled water', 5.16),
    (N'FP007', N'Picnic basket for two', 51.75),
    (N'FP007', N'Popcorn', 8.05),
    (N'FP007', N'Lemonade', 5.75),
    (N'FP007', N'Cheese plate', 20.70),
    (N'FP007', N'S''mores kit', 11.50),
    (N'FP007', N'Bottle of rose', 43.70),
    (N'FP008', N'Popcorn bucket', 10.35),
    (N'FP008', N'Cheeseburger', 9.77),
    (N'FP008', N'Hot dog', 5.75),
    (N'FP008', N'Chili cheese fries', 8.62),
    (N'FP008', N'Nachos', 7.47),
    (N'FP008', N'Soda', 4.02),
    (N'FP008', N'Funnel cake', 6.90);

COMMIT TRANSACTION;
GO
