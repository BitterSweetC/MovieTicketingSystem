/*
 * 01_schema.sql
 * Creates the movie_ticketing database and all of its tables for the Movie Ticketing System.
 * Target: Microsoft SQL Server 2022. Safe to run again: it drops and recreates every table,
 * so all data is lost. The data is in sql/data, one file per table, run in name order after
 * this file. The program runs it only for a new or empty database (DatabaseLoader).
 *
 * Naming rules: lower case with underscores, singular table names, no reserved words,
 * columns never start with their table name (except the table's own *_id key), booleans
 * start with is_. Constraints: pk_ primary key, fk_ foreign key, uq_ unique, ck_ check,
 * df_ default, idx_ nonclustered index.
 * Text and number columns default to '' and 0; NULL is used only for optional foreign keys
 * and optional date/times, so the Java code treats '' as "not set".
 */

IF DB_ID(N'movie_ticketing') IS NULL
    CREATE DATABASE movie_ticketing;
GO

USE movie_ticketing;
GO

/* Drop existing tables, children before parents. */
DROP TABLE IF EXISTS dbo.menu_item;
DROP TABLE IF EXISTS dbo.theater_food_provider;
DROP TABLE IF EXISTS dbo.food_provider;
DROP TABLE IF EXISTS dbo.service_request;
DROP TABLE IF EXISTS dbo.service_category;
DROP TABLE IF EXISTS dbo.service;
DROP TABLE IF EXISTS dbo.ticket;
DROP TABLE IF EXISTS dbo.booking_parking;
DROP TABLE IF EXISTS dbo.booking_seat;
DROP TABLE IF EXISTS dbo.booking_show;
DROP TABLE IF EXISTS dbo.booking;
DROP TABLE IF EXISTS dbo.account_history;
DROP TABLE IF EXISTS dbo.account;
DROP TABLE IF EXISTS dbo.customer;
DROP TABLE IF EXISTS dbo.movie_show;
DROP TABLE IF EXISTS dbo.theater_seat_price;
DROP TABLE IF EXISTS dbo.parking_space;
DROP TABLE IF EXISTS dbo.seat;
DROP TABLE IF EXISTS dbo.screening_area;
DROP TABLE IF EXISTS dbo.theater;
DROP TABLE IF EXISTS dbo.movie_genre;
DROP TABLE IF EXISTS dbo.movie;
GO

/*
 * Table movie
 * A film that can be shown. Its genres are in movie_genre.
 */
CREATE TABLE dbo.movie (
    movie_id         nvarchar(40)   NOT NULL,
    title            nvarchar(200)  NOT NULL CONSTRAINT df_movie_title DEFAULT '',
    description      nvarchar(1000) NOT NULL CONSTRAINT df_movie_description DEFAULT '',
    audio_language   nvarchar(30)   NOT NULL CONSTRAINT df_movie_audio_language DEFAULT '',
    age_rating       varchar(5)     NOT NULL CONSTRAINT df_movie_age_rating DEFAULT '',
    release_date     date           NOT NULL,
    end_date         date           NOT NULL,
    duration_minutes smallint       NOT NULL CONSTRAINT df_movie_duration_minutes DEFAULT 0,
    view_count       int            NOT NULL CONSTRAINT df_movie_view_count DEFAULT 0,
    poster_file      nvarchar(100)  NOT NULL CONSTRAINT df_movie_poster_file DEFAULT '',
    CONSTRAINT pk_movie PRIMARY KEY CLUSTERED (movie_id),
    CONSTRAINT ck_movie_age_rating CHECK (age_rating IN ('', 'G', 'PG', 'PG-13', 'R', 'NC-17')),
    CONSTRAINT ck_movie_duration_minutes CHECK (duration_minutes > 0),
    CONSTRAINT ck_movie_view_count CHECK (view_count >= 0),
    CONSTRAINT ck_movie_date_range CHECK (end_date >= release_date)
);
CREATE NONCLUSTERED INDEX idx_movie_release_date ON dbo.movie (release_date);
GO

/*
 * Table movie_genre
 * The genres of a movie, one row per genre, so a movie can have several.
 */
CREATE TABLE dbo.movie_genre (
    movie_id nvarchar(40) NOT NULL,
    genre    nvarchar(50) NOT NULL,
    CONSTRAINT pk_movie_genre PRIMARY KEY CLUSTERED (movie_id, genre),
    CONSTRAINT fk_movie_genre_movie_id FOREIGN KEY (movie_id) REFERENCES dbo.movie (movie_id)
);
CREATE NONCLUSTERED INDEX idx_movie_genre_genre ON dbo.movie_genre (genre);
GO

/*
 * Table theater
 * A theater of one kind: indoor, outdoor or drive-in (R01).
 */
CREATE TABLE dbo.theater (
    theater_id   nvarchar(40)  NOT NULL,
    display_name nvarchar(100) NOT NULL CONSTRAINT df_theater_display_name DEFAULT '',
    city         nvarchar(100) NOT NULL CONSTRAINT df_theater_city DEFAULT '',
    address      nvarchar(200) NOT NULL CONSTRAINT df_theater_address DEFAULT '',
    venue_type   varchar(10)   NOT NULL CONSTRAINT df_theater_venue_type DEFAULT '',
    CONSTRAINT pk_theater PRIMARY KEY CLUSTERED (theater_id),
    CONSTRAINT ck_theater_venue_type CHECK (venue_type IN ('INDOOR', 'OUTDOOR', 'DRIVE_IN'))
);
CREATE NONCLUSTERED INDEX idx_theater_city ON dbo.theater (city);
GO

/*
 * Table screening_area
 * An auditorium, outdoor area or drive-in lot inside a theater. Its kind comes from theater.venue_type (kept only there, to stay in 3NF).
 */
CREATE TABLE dbo.screening_area (
    area_id            nvarchar(40)  NOT NULL,
    theater_id         nvarchar(40)  NOT NULL,
    display_name       nvarchar(100) NOT NULL CONSTRAINT df_screening_area_display_name DEFAULT '',
    room_format        varchar(10)   NOT NULL CONSTRAINT df_screening_area_room_format DEFAULT '',
    admission_capacity int           NOT NULL CONSTRAINT df_screening_area_admission_capacity DEFAULT 0,
    pickup_point       nvarchar(200) NOT NULL CONSTRAINT df_screening_area_pickup_point DEFAULT '',
    CONSTRAINT pk_screening_area PRIMARY KEY CLUSTERED (area_id),
    CONSTRAINT fk_screening_area_theater_id FOREIGN KEY (theater_id) REFERENCES dbo.theater (theater_id),
    CONSTRAINT ck_screening_area_room_format CHECK (room_format IN ('', 'REGULAR', 'THREE_D', 'DOLBY')),
    CONSTRAINT ck_screening_area_admission_capacity CHECK (admission_capacity >= 0)
);
CREATE NONCLUSTERED INDEX idx_screening_area_theater_id ON dbo.screening_area (theater_id);
GO

/*
 * Table seat
 * A seat in an indoor auditorium, including wheelchair spaces and companion seats. Free or taken is worked out per show from active bookings, never stored here.
 */
CREATE TABLE dbo.seat (
    seat_id            nvarchar(40) NOT NULL,
    area_id            nvarchar(40) NOT NULL,
    row_label          nvarchar(5)  NOT NULL CONSTRAINT df_seat_row_label DEFAULT '',
    column_number      smallint     NOT NULL CONSTRAINT df_seat_column_number DEFAULT 0,
    category           varchar(10)  NOT NULL CONSTRAINT df_seat_category DEFAULT '',
    accessibility_type varchar(10)  NOT NULL CONSTRAINT df_seat_accessibility_type DEFAULT '',
    CONSTRAINT pk_seat PRIMARY KEY CLUSTERED (seat_id),
    CONSTRAINT fk_seat_area_id FOREIGN KEY (area_id) REFERENCES dbo.screening_area (area_id),
    CONSTRAINT uq_seat_position UNIQUE NONCLUSTERED (area_id, row_label, column_number),
    CONSTRAINT ck_seat_column_number CHECK (column_number > 0),
    CONSTRAINT ck_seat_category CHECK (category IN ('BASIC', 'ENHANCED', 'LUXURY')),
    CONSTRAINT ck_seat_accessibility_type CHECK (accessibility_type IN ('', 'WHEELCHAIR', 'COMPANION'))
);
GO

/*
 * Table parking_space
 * A parking space in a drive-in area, sold instead of a seat (R03).
 */
CREATE TABLE dbo.parking_space (
    space_id nvarchar(40) NOT NULL,
    area_id  nvarchar(40) NOT NULL,
    label    nvarchar(20) NOT NULL CONSTRAINT df_parking_space_label DEFAULT '',
    CONSTRAINT pk_parking_space PRIMARY KEY CLUSTERED (space_id),
    CONSTRAINT fk_parking_space_area_id FOREIGN KEY (area_id) REFERENCES dbo.screening_area (area_id),
    CONSTRAINT uq_parking_space_label UNIQUE NONCLUSTERED (area_id, label)
);
GO

/*
 * Table theater_seat_price
 * Extra price an indoor theater charges per seat category, so prices differ between theaters (R02).
 */
CREATE TABLE dbo.theater_seat_price (
    theater_id nvarchar(40)  NOT NULL,
    category   varchar(10)   NOT NULL,
    surcharge  decimal(10,2) NOT NULL CONSTRAINT df_theater_seat_price_surcharge DEFAULT 0,
    CONSTRAINT pk_theater_seat_price PRIMARY KEY CLUSTERED (theater_id, category),
    CONSTRAINT fk_theater_seat_price_theater_id FOREIGN KEY (theater_id) REFERENCES dbo.theater (theater_id),
    CONSTRAINT ck_theater_seat_price_category CHECK (category IN ('BASIC', 'ENHANCED', 'LUXURY')),
    CONSTRAINT ck_theater_seat_price_surcharge CHECK (surcharge >= 0)
);
GO

/*
 * Table movie_show
 * One showing of one movie in one screening area. Named movie_show because SHOW is a keyword.
 */
CREATE TABLE dbo.movie_show (
    show_id       nvarchar(40)  NOT NULL,
    movie_id      nvarchar(40)  NOT NULL,
    area_id       nvarchar(40)  NOT NULL,
    start_time    datetime2(0)  NOT NULL,
    end_time      datetime2(0)  NOT NULL,
    base_price    decimal(10,2) NOT NULL CONSTRAINT df_movie_show_base_price DEFAULT 0,
    pair_id       nvarchar(40)  NOT NULL CONSTRAINT df_movie_show_pair_id DEFAULT '',
    sales_open_at datetime2(0)  NULL,
    CONSTRAINT pk_movie_show PRIMARY KEY CLUSTERED (show_id),
    CONSTRAINT fk_movie_show_movie_id FOREIGN KEY (movie_id) REFERENCES dbo.movie (movie_id),
    CONSTRAINT fk_movie_show_area_id FOREIGN KEY (area_id) REFERENCES dbo.screening_area (area_id),
    CONSTRAINT ck_movie_show_base_price CHECK (base_price >= 0),
    CONSTRAINT ck_movie_show_time_range CHECK (end_time > start_time)
);
CREATE NONCLUSTERED INDEX idx_movie_show_movie_id ON dbo.movie_show (movie_id);
CREATE NONCLUSTERED INDEX idx_movie_show_area_start ON dbo.movie_show (area_id, start_time);
CREATE NONCLUSTERED INDEX idx_movie_show_pair_id ON dbo.movie_show (pair_id);
GO

/*
 * Table customer
 * A customer. member_level 1 = preferred customer (R11); the upgrade payment is recorded here.
 */
CREATE TABLE dbo.customer (
    customer_id               nvarchar(40)  NOT NULL,
    full_name                 nvarchar(100) NOT NULL CONSTRAINT df_customer_full_name DEFAULT '',
    email                     nvarchar(200) NOT NULL CONSTRAINT df_customer_email DEFAULT '',
    member_level              tinyint       NOT NULL CONSTRAINT df_customer_member_level DEFAULT 0,
    upgraded_at               datetime2(0)  NULL,
    upgrade_payment_reference nvarchar(60)  NOT NULL CONSTRAINT df_customer_upgrade_payment_reference DEFAULT '',
    CONSTRAINT pk_customer PRIMARY KEY CLUSTERED (customer_id),
    CONSTRAINT uq_customer_email UNIQUE NONCLUSTERED (email),
    CONSTRAINT ck_customer_member_level CHECK (member_level IN (0, 1)),
    CONSTRAINT ck_customer_upgrade CHECK ((member_level = 0 AND upgraded_at IS NULL) OR (member_level = 1 AND upgraded_at IS NOT NULL))
);
GO

/*
 * Table account
 * Login details of a customer. Only a PBKDF2 hash and its salt are stored, never the password.
 */
CREATE TABLE dbo.account (
    account_id    nvarchar(40) NOT NULL,
    customer_id   nvarchar(40) NOT NULL,
    user_name     nvarchar(50) NOT NULL CONSTRAINT df_account_user_name DEFAULT '',
    password_hash varchar(100) NOT NULL CONSTRAINT df_account_password_hash DEFAULT '',
    password_salt varchar(50)  NOT NULL CONSTRAINT df_account_password_salt DEFAULT '',
    created_at    datetime2(0) NOT NULL,
    CONSTRAINT pk_account PRIMARY KEY CLUSTERED (account_id),
    CONSTRAINT fk_account_customer_id FOREIGN KEY (customer_id) REFERENCES dbo.customer (customer_id),
    CONSTRAINT uq_account_customer_id UNIQUE NONCLUSTERED (customer_id),
    CONSTRAINT uq_account_user_name UNIQUE NONCLUSTERED (user_name)
);
GO

/*
 * Table account_history
 * Changes a customer made to their account (name or e-mail), listed in the Account Center.
 */
CREATE TABLE dbo.account_history (
    history_id         bigint        IDENTITY(1, 1) NOT NULL,
    customer_id        nvarchar(40)  NOT NULL,
    action_description nvarchar(100) NOT NULL,
    changed_at         datetime2(0)  NOT NULL,
    CONSTRAINT pk_account_history PRIMARY KEY CLUSTERED (history_id),
    CONSTRAINT fk_account_history_customer_id FOREIGN KEY (customer_id) REFERENCES dbo.customer (customer_id)
);
CREATE NONCLUSTERED INDEX idx_account_history_customer_id ON dbo.account_history (customer_id);
GO

/*
 * Table booking
 * One purchase. A double feature is one booking with two shows, paid once (R05).
 */
CREATE TABLE dbo.booking (
    booking_id        nvarchar(40)  NOT NULL,
    confirmation_code varchar(8)    NOT NULL CONSTRAINT df_booking_confirmation_code DEFAULT '',
    customer_id       nvarchar(40)  NOT NULL,
    current_status    varchar(10)   NOT NULL CONSTRAINT df_booking_current_status DEFAULT '',
    admission_count   int           NOT NULL CONSTRAINT df_booking_admission_count DEFAULT 0,
    total_price       decimal(10,2) NOT NULL CONSTRAINT df_booking_total_price DEFAULT 0,
    created_at        datetime2(0)  NOT NULL,
    expires_at        datetime2(0)  NOT NULL,
    paid_at           datetime2(0)  NULL,
    cancelled_at      datetime2(0)  NULL,
    payment_reference nvarchar(60)  NOT NULL CONSTRAINT df_booking_payment_reference DEFAULT '',
    refund_reference  nvarchar(60)  NOT NULL CONSTRAINT df_booking_refund_reference DEFAULT '',
    CONSTRAINT pk_booking PRIMARY KEY CLUSTERED (booking_id),
    CONSTRAINT fk_booking_customer_id FOREIGN KEY (customer_id) REFERENCES dbo.customer (customer_id),
    CONSTRAINT uq_booking_confirmation_code UNIQUE NONCLUSTERED (confirmation_code),
    CONSTRAINT ck_booking_confirmation_code CHECK (LEN(confirmation_code) = 8),
    CONSTRAINT ck_booking_current_status CHECK (current_status IN ('RESERVED', 'CONFIRMED', 'EXPIRED', 'CANCELLED')),
    CONSTRAINT ck_booking_admission_count CHECK (admission_count >= 0),
    CONSTRAINT ck_booking_total_price CHECK (total_price >= 0),
    CONSTRAINT ck_booking_expiry CHECK (expires_at > created_at),
    CONSTRAINT ck_booking_status_times CHECK ((current_status IN ('RESERVED', 'EXPIRED') AND paid_at IS NULL AND cancelled_at IS NULL) OR (current_status = 'CONFIRMED' AND paid_at IS NOT NULL AND cancelled_at IS NULL) OR (current_status = 'CANCELLED' AND cancelled_at IS NOT NULL)),
    CONSTRAINT ck_booking_payment CHECK ((paid_at IS NULL AND payment_reference = '') OR (paid_at IS NOT NULL AND payment_reference <> '')),
    CONSTRAINT ck_booking_refund CHECK (refund_reference = '' OR (current_status = 'CANCELLED' AND paid_at IS NOT NULL)),
    CONSTRAINT ck_booking_event_order CHECK ((paid_at IS NULL OR paid_at >= created_at) AND (cancelled_at IS NULL OR cancelled_at >= created_at))
);
CREATE NONCLUSTERED INDEX idx_booking_customer_id ON dbo.booking (customer_id);
CREATE NONCLUSTERED INDEX idx_booking_status_expiry ON dbo.booking (current_status, expires_at);
GO

/*
 * Table booking_show
 * Link table: the show or shows of a booking (1 row indoor, 2 rows for a double feature).
 */
CREATE TABLE dbo.booking_show (
    booking_id nvarchar(40) NOT NULL,
    show_id    nvarchar(40) NOT NULL,
    CONSTRAINT pk_booking_show PRIMARY KEY CLUSTERED (booking_id, show_id),
    CONSTRAINT fk_booking_show_booking_id FOREIGN KEY (booking_id) REFERENCES dbo.booking (booking_id),
    CONSTRAINT fk_booking_show_show_id FOREIGN KEY (show_id) REFERENCES dbo.movie_show (show_id)
);
CREATE NONCLUSTERED INDEX idx_booking_show_show_id ON dbo.booking_show (show_id);
GO

/*
 * Table booking_seat
 * Seats held by an indoor booking, each with the price it was sold at.
 */
CREATE TABLE dbo.booking_seat (
    booking_id nvarchar(40)  NOT NULL,
    seat_id    nvarchar(40)  NOT NULL,
    unit_price decimal(10,2) NOT NULL CONSTRAINT df_booking_seat_unit_price DEFAULT 0,
    CONSTRAINT pk_booking_seat PRIMARY KEY CLUSTERED (booking_id, seat_id),
    CONSTRAINT fk_booking_seat_booking_id FOREIGN KEY (booking_id) REFERENCES dbo.booking (booking_id),
    CONSTRAINT fk_booking_seat_seat_id FOREIGN KEY (seat_id) REFERENCES dbo.seat (seat_id),
    CONSTRAINT ck_booking_seat_unit_price CHECK (unit_price >= 0)
);
CREATE NONCLUSTERED INDEX idx_booking_seat_seat_id ON dbo.booking_seat (seat_id);
GO

/*
 * Table booking_parking
 * Parking spaces held by a drive-in booking, each with the price it was sold at.
 */
CREATE TABLE dbo.booking_parking (
    booking_id nvarchar(40)  NOT NULL,
    space_id   nvarchar(40)  NOT NULL,
    unit_price decimal(10,2) NOT NULL CONSTRAINT df_booking_parking_unit_price DEFAULT 0,
    CONSTRAINT pk_booking_parking PRIMARY KEY CLUSTERED (booking_id, space_id),
    CONSTRAINT fk_booking_parking_booking_id FOREIGN KEY (booking_id) REFERENCES dbo.booking (booking_id),
    CONSTRAINT fk_booking_parking_space_id FOREIGN KEY (space_id) REFERENCES dbo.parking_space (space_id),
    CONSTRAINT ck_booking_parking_unit_price CHECK (unit_price >= 0)
);
CREATE NONCLUSTERED INDEX idx_booking_parking_space_id ON dbo.booking_parking (space_id);
GO

/*
 * Table ticket
 * An e-ticket issued when a booking is paid (B07): for a seat, a parking space, or one outdoor admission.
 */
CREATE TABLE dbo.ticket (
    ticket_id  nvarchar(40) NOT NULL,
    booking_id nvarchar(40) NOT NULL,
    seat_id    nvarchar(40) NULL,
    space_id   nvarchar(40) NULL,
    issued_at  datetime2(0) NOT NULL,
    CONSTRAINT pk_ticket PRIMARY KEY CLUSTERED (ticket_id),
    CONSTRAINT fk_ticket_booking_id FOREIGN KEY (booking_id) REFERENCES dbo.booking (booking_id),
    CONSTRAINT fk_ticket_seat_id FOREIGN KEY (seat_id) REFERENCES dbo.seat (seat_id),
    CONSTRAINT fk_ticket_space_id FOREIGN KEY (space_id) REFERENCES dbo.parking_space (space_id),
    CONSTRAINT ck_ticket_one_location CHECK (seat_id IS NULL OR space_id IS NULL)
);
CREATE NONCLUSTERED INDEX idx_ticket_booking_id ON dbo.ticket (booking_id);
CREATE NONCLUSTERED INDEX idx_ticket_seat_id ON dbo.ticket (seat_id);
CREATE NONCLUSTERED INDEX idx_ticket_space_id ON dbo.ticket (space_id);
GO

/*
 * Table service
 * An extra service: a seat service for LUXURY tickets or a membership service for preferred customers.
 */
CREATE TABLE dbo.service (
    service_id         nvarchar(40)  NOT NULL,
    display_name       nvarchar(100) NOT NULL CONSTRAINT df_service_display_name DEFAULT '',
    description        nvarchar(500) NOT NULL CONSTRAINT df_service_description DEFAULT '',
    eligibility_type   varchar(20)   NOT NULL CONSTRAINT df_service_eligibility_type DEFAULT '',
    is_once_per_ticket bit           NOT NULL CONSTRAINT df_service_is_once_per_ticket DEFAULT 0,
    CONSTRAINT pk_service PRIMARY KEY CLUSTERED (service_id),
    CONSTRAINT ck_service_eligibility_type CHECK (eligibility_type IN ('SEAT_SERVICE', 'MEMBERSHIP_SERVICE'))
);
GO

/*
 * Table service_category
 * Link table: seat categories a seat service is offered for (eligibleSeatCategories).
 */
CREATE TABLE dbo.service_category (
    service_id nvarchar(40) NOT NULL,
    category   varchar(10)  NOT NULL,
    CONSTRAINT pk_service_category PRIMARY KEY CLUSTERED (service_id, category),
    CONSTRAINT fk_service_category_service_id FOREIGN KEY (service_id) REFERENCES dbo.service (service_id),
    CONSTRAINT ck_service_category_category CHECK (category IN ('BASIC', 'ENHANCED', 'LUXURY'))
);
GO

/*
 * Table service_request
 * One request for a service. Used to refuse a second First Class Service on the same ticket.
 */
CREATE TABLE dbo.service_request (
    request_id   nvarchar(40) NOT NULL,
    customer_id  nvarchar(40) NOT NULL,
    service_id   nvarchar(40) NOT NULL,
    ticket_id    nvarchar(40) NULL,
    requested_at datetime2(0) NOT NULL,
    CONSTRAINT pk_service_request PRIMARY KEY CLUSTERED (request_id),
    CONSTRAINT fk_service_request_customer_id FOREIGN KEY (customer_id) REFERENCES dbo.customer (customer_id),
    CONSTRAINT fk_service_request_service_id FOREIGN KEY (service_id) REFERENCES dbo.service (service_id),
    CONSTRAINT fk_service_request_ticket_id FOREIGN KEY (ticket_id) REFERENCES dbo.ticket (ticket_id)
);
CREATE NONCLUSTERED INDEX idx_service_request_customer_id ON dbo.service_request (customer_id);
CREATE NONCLUSTERED INDEX idx_service_request_service_id ON dbo.service_request (service_id);
CREATE NONCLUSTERED INDEX idx_service_request_ticket_id ON dbo.service_request (ticket_id);
GO

/*
 * Table food_provider
 * A concession stand or a food delivery service (R04).
 */
CREATE TABLE dbo.food_provider (
    provider_id      nvarchar(40)  NOT NULL,
    fulfillment_type varchar(10)   NOT NULL CONSTRAINT df_food_provider_fulfillment_type DEFAULT '',
    display_name     nvarchar(100) NOT NULL CONSTRAINT df_food_provider_display_name DEFAULT '',
    location         nvarchar(200) NOT NULL CONSTRAINT df_food_provider_location DEFAULT '',
    CONSTRAINT pk_food_provider PRIMARY KEY CLUSTERED (provider_id),
    CONSTRAINT ck_food_provider_fulfillment_type CHECK (fulfillment_type IN ('CONCESSION', 'DELIVERY'))
);
GO

/*
 * Table theater_food_provider
 * Link table: the food providers serving each theater (B05).
 */
CREATE TABLE dbo.theater_food_provider (
    theater_id  nvarchar(40) NOT NULL,
    provider_id nvarchar(40) NOT NULL,
    CONSTRAINT pk_theater_food_provider PRIMARY KEY CLUSTERED (theater_id, provider_id),
    CONSTRAINT fk_theater_food_provider_theater_id FOREIGN KEY (theater_id) REFERENCES dbo.theater (theater_id),
    CONSTRAINT fk_theater_food_provider_provider_id FOREIGN KEY (provider_id) REFERENCES dbo.food_provider (provider_id)
);
CREATE NONCLUSTERED INDEX idx_theater_food_provider_provider_id ON dbo.theater_food_provider (provider_id);
GO

/*
 * Table menu_item
 * One item on a food provider's menu. Food orders are not stored.
 */
CREATE TABLE dbo.menu_item (
    provider_id nvarchar(40)  NOT NULL,
    item_name   nvarchar(100) NOT NULL,
    price       decimal(10,2) NOT NULL CONSTRAINT df_menu_item_price DEFAULT 0,
    CONSTRAINT pk_menu_item PRIMARY KEY CLUSTERED (provider_id, item_name),
    CONSTRAINT fk_menu_item_provider_id FOREIGN KEY (provider_id) REFERENCES dbo.food_provider (provider_id),
    CONSTRAINT ck_menu_item_price CHECK (price >= 0)
);
GO

/* Descriptions of every table and column (shown in SSMS and Azure Data Studio). */
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'A film that can be shown. Its genres are in movie_genre.',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Primary key, for example M001',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie',
    @level2type = N'COLUMN', @level2name = N'movie_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Movie title; searchable (R07)',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie',
    @level2type = N'COLUMN', @level2name = N'title';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Synopsis shown on the movie details screen',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie',
    @level2type = N'COLUMN', @level2name = N'description';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Spoken language of the movie, for example English',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie',
    @level2type = N'COLUMN', @level2name = N'audio_language';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Age rating; empty string = not rated',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie',
    @level2type = N'COLUMN', @level2name = N'age_rating';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'First day in theaters; searchable (R07)',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie',
    @level2type = N'COLUMN', @level2name = N'release_date';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Last day in theaters',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie',
    @level2type = N'COLUMN', @level2name = N'end_date';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Running time in minutes',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie',
    @level2type = N'COLUMN', @level2name = N'duration_minutes';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Times the details screen was opened; drives the popularity sort (B01)',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie',
    @level2type = N'COLUMN', @level2name = N'view_count';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Cover image file in src/main/resources/posters/; empty string = default.png',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie',
    @level2type = N'COLUMN', @level2name = N'poster_file';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'The genres of a movie, one row per genre, so a movie can have several.',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie_genre';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Movie that has this genre; references movie',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie_genre',
    @level2type = N'COLUMN', @level2name = N'movie_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Genre, for example Action or Comedy; searchable (R07)',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie_genre',
    @level2type = N'COLUMN', @level2name = N'genre';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'A theater of one kind: indoor, outdoor or drive-in (R01).',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'theater';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Primary key, for example T001',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'theater',
    @level2type = N'COLUMN', @level2name = N'theater_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Theater name shown to customers',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'theater',
    @level2type = N'COLUMN', @level2name = N'display_name';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'City; customers browse by city (R06)',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'theater',
    @level2type = N'COLUMN', @level2name = N'city';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Street address',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'theater',
    @level2type = N'COLUMN', @level2name = N'address';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Kind of theater; the DAO builds IndoorTheater, OutdoorTheater or DriveInTheater from it. Its screening areas are of the same kind',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'theater',
    @level2type = N'COLUMN', @level2name = N'venue_type';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'An auditorium, outdoor area or drive-in lot inside a theater. Its kind comes from theater.venue_type (kept only there, to stay in 3NF).',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'screening_area';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Primary key, unique across all theaters, for example I101',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'screening_area',
    @level2type = N'COLUMN', @level2name = N'area_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Theater that owns this area; references theater',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'screening_area',
    @level2type = N'COLUMN', @level2name = N'theater_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Area name shown to customers; may repeat between theaters',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'screening_area',
    @level2type = N'COLUMN', @level2name = N'display_name';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Indoor rooms only (B11): REGULAR, THREE_D or DOLBY; empty string for outdoor and drive-in areas',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'screening_area',
    @level2type = N'COLUMN', @level2name = N'room_format';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Outdoor areas only: people allowed per show; 0 for other areas',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'screening_area',
    @level2type = N'COLUMN', @level2name = N'admission_capacity';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Outdoor areas only: where delivered food is collected; empty string for other areas',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'screening_area',
    @level2type = N'COLUMN', @level2name = N'pickup_point';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'A seat in an indoor auditorium, including wheelchair spaces and companion seats. Free or taken is worked out per show from active bookings, never stored here.',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'seat';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Primary key, unique across all auditoriums, for example I101-A1',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'seat',
    @level2type = N'COLUMN', @level2name = N'seat_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Indoor auditorium the seat is in; references screening_area',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'seat',
    @level2type = N'COLUMN', @level2name = N'area_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Row letter shown on the seat map, for example A',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'seat',
    @level2type = N'COLUMN', @level2name = N'row_label';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Position in the row, starting at 1; gaps in the numbers are empty grid cells (B04)',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'seat',
    @level2type = N'COLUMN', @level2name = N'column_number';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Seat category (R02): BASIC, ENHANCED or LUXURY',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'seat',
    @level2type = N'COLUMN', @level2name = N'category';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'WHEELCHAIR = space for a wheelchair user (no fixed seat); COMPANION = fixed seat next to a wheelchair space; empty string = standard seat. Priced by its category like any other seat',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'seat',
    @level2type = N'COLUMN', @level2name = N'accessibility_type';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'A parking space in a drive-in area, sold instead of a seat (R03).',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'parking_space';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Primary key, unique across all areas, for example D101-P01',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'parking_space',
    @level2type = N'COLUMN', @level2name = N'space_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Drive-in area the space is in; references screening_area',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'parking_space',
    @level2type = N'COLUMN', @level2name = N'area_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Label painted on the space, for example P01',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'parking_space',
    @level2type = N'COLUMN', @level2name = N'label';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Extra price an indoor theater charges per seat category, so prices differ between theaters (R02).',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'theater_seat_price';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Indoor theater; references theater',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'theater_seat_price',
    @level2type = N'COLUMN', @level2name = N'theater_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Seat category the surcharge applies to',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'theater_seat_price',
    @level2type = N'COLUMN', @level2name = N'category';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Amount added to the show base_price for a seat of this category',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'theater_seat_price',
    @level2type = N'COLUMN', @level2name = N'surcharge';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'One showing of one movie in one screening area. Named movie_show because SHOW is a keyword.',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie_show';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Primary key',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie_show',
    @level2type = N'COLUMN', @level2name = N'show_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Movie being shown; references movie',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie_show',
    @level2type = N'COLUMN', @level2name = N'movie_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Screening area; references screening_area',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie_show',
    @level2type = N'COLUMN', @level2name = N'area_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Start, theater local time; sales close at this moment (B03)',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie_show',
    @level2type = N'COLUMN', @level2name = N'start_time';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'End, theater local time',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie_show',
    @level2type = N'COLUMN', @level2name = N'end_time';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Ticket price before seat surcharges; 3D and Dolby shows simply have a higher base price (B11)',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie_show',
    @level2type = N'COLUMN', @level2name = N'base_price';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Shared by the two shows of a double feature (R05); empty string for indoor shows',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie_show',
    @level2type = N'COLUMN', @level2name = N'pair_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Members may book from this time, others 24 hours later (B09); NULL = open to everyone',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'movie_show',
    @level2type = N'COLUMN', @level2name = N'sales_open_at';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'A customer. member_level 1 = preferred customer (R11); the upgrade payment is recorded here.',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'customer';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Primary key, for example C001',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'customer',
    @level2type = N'COLUMN', @level2name = N'customer_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Customer''s full name',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'customer',
    @level2type = N'COLUMN', @level2name = N'full_name';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'E-mail address, unique; can be used to log in',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'customer',
    @level2type = N'COLUMN', @level2name = N'email';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'0 = BASIC, 1 = PREFERRED',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'customer',
    @level2type = N'COLUMN', @level2name = N'member_level';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'When the 40.00 upgrade was paid; NULL while member_level = 0',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'customer',
    @level2type = N'COLUMN', @level2name = N'upgraded_at';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Payment reference of the upgrade fee; empty string while member_level = 0',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'customer',
    @level2type = N'COLUMN', @level2name = N'upgrade_payment_reference';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Login details of a customer. Only a PBKDF2 hash and its salt are stored, never the password.',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'account';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Primary key, for example A001',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'account',
    @level2type = N'COLUMN', @level2name = N'account_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Owner of the account, one account per customer; references customer',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'account',
    @level2type = N'COLUMN', @level2name = N'customer_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Login name, unique; customers may also log in with their e-mail',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'account',
    @level2type = N'COLUMN', @level2name = N'user_name';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'PBKDF2WithHmacSHA256 hash, 65536 iterations, 256 bits, Base64',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'account',
    @level2type = N'COLUMN', @level2name = N'password_hash';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Random 16-byte salt, Base64',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'account',
    @level2type = N'COLUMN', @level2name = N'password_salt';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'When the account was registered',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'account',
    @level2type = N'COLUMN', @level2name = N'created_at';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Changes a customer made to their account (name or e-mail), listed in the Account Center.',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'account_history';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Primary key, numbered by the database',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'account_history',
    @level2type = N'COLUMN', @level2name = N'history_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Customer whose account changed; references customer',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'account_history',
    @level2type = N'COLUMN', @level2name = N'customer_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'What changed, for example Name updated',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'account_history',
    @level2type = N'COLUMN', @level2name = N'action_description';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'When the change was made, in local time',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'account_history',
    @level2type = N'COLUMN', @level2name = N'changed_at';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'One purchase. A double feature is one booking with two shows, paid once (R05).',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Primary key, BK- plus a UUID',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking',
    @level2type = N'COLUMN', @level2name = N'booking_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Short code shown on the e-ticket and in My Bookings, e.g. K7Q2MX9A: 8 upper-case letters and digits, generated when the booking is created; the customer quotes it at the box office (B07)',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking',
    @level2type = N'COLUMN', @level2name = N'confirmation_code';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Customer who made the booking; references customer',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking',
    @level2type = N'COLUMN', @level2name = N'customer_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'RESERVED (unpaid, held until expires_at), CONFIRMED (paid), EXPIRED or CANCELLED',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking',
    @level2type = N'COLUMN', @level2name = N'current_status';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Outdoor bookings: number of people (R03); 0 otherwise',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking',
    @level2type = N'COLUMN', @level2name = N'admission_count';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Price fixed when the booking is created: the sum of unit_price in booking_seat or booking_parking; outdoor: the first show''s base_price x admission_count',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking',
    @level2type = N'COLUMN', @level2name = N'total_price';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'When the booking was created',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking',
    @level2type = N'COLUMN', @level2name = N'created_at';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'End of the unpaid hold: the earlier of created_at + 10 minutes and the sales cutoff (B03)',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking',
    @level2type = N'COLUMN', @level2name = N'expires_at';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'When the payment succeeded; NULL until paid',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking',
    @level2type = N'COLUMN', @level2name = N'paid_at';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'When the booking was cancelled; NULL unless current_status = CANCELLED',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking',
    @level2type = N'COLUMN', @level2name = N'cancelled_at';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Set on checkout; empty string while unpaid. Paying twice charges once (B08)',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking',
    @level2type = N'COLUMN', @level2name = N'payment_reference';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Set only when a member cancels a paid booking; empty string otherwise',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking',
    @level2type = N'COLUMN', @level2name = N'refund_reference';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Link table: the show or shows of a booking (1 row indoor, 2 rows for a double feature).',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking_show';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'References booking',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking_show',
    @level2type = N'COLUMN', @level2name = N'booking_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'References movie_show',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking_show',
    @level2type = N'COLUMN', @level2name = N'show_id';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Seats held by an indoor booking, each with the price it was sold at.',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking_seat';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'References booking',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking_seat',
    @level2type = N'COLUMN', @level2name = N'booking_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'References seat',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking_seat',
    @level2type = N'COLUMN', @level2name = N'seat_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Price of this seat when the booking was made: the show base_price + the theater surcharge for its category. Kept even if prices change later',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking_seat',
    @level2type = N'COLUMN', @level2name = N'unit_price';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Parking spaces held by a drive-in booking, each with the price it was sold at.',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking_parking';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'References booking',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking_parking',
    @level2type = N'COLUMN', @level2name = N'booking_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'References parking_space',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking_parking',
    @level2type = N'COLUMN', @level2name = N'space_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Price of this space when the booking was made: the first show''s base_price (a double feature is paid once). Kept even if prices change later',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'booking_parking',
    @level2type = N'COLUMN', @level2name = N'unit_price';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'An e-ticket issued when a booking is paid (B07): for a seat, a parking space, or one outdoor admission.',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'ticket';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Primary key, TK- plus a UUID',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'ticket',
    @level2type = N'COLUMN', @level2name = N'ticket_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Paid booking; references booking',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'ticket',
    @level2type = N'COLUMN', @level2name = N'booking_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Indoor tickets: the seat; NULL otherwise (optional foreign key)',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'ticket',
    @level2type = N'COLUMN', @level2name = N'seat_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Drive-in tickets: the parking space; NULL otherwise (optional foreign key)',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'ticket',
    @level2type = N'COLUMN', @level2name = N'space_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'When the ticket was issued',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'ticket',
    @level2type = N'COLUMN', @level2name = N'issued_at';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'An extra service: a seat service for LUXURY tickets or a membership service for preferred customers.',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'service';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Primary key, for example SV001',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'service',
    @level2type = N'COLUMN', @level2name = N'service_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Service name shown to customers',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'service',
    @level2type = N'COLUMN', @level2name = N'display_name';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'What the customer gets',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'service',
    @level2type = N'COLUMN', @level2name = N'description';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'SEAT_SERVICE needs a paid ticket for an eligible seat; MEMBERSHIP_SERVICE needs member_level = 1',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'service',
    @level2type = N'COLUMN', @level2name = N'eligibility_type';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'1 = may be requested only once per ticket (First Class Service); 0 = any number of times',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'service',
    @level2type = N'COLUMN', @level2name = N'is_once_per_ticket';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Link table: seat categories a seat service is offered for (eligibleSeatCategories).',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'service_category';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'References service',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'service_category',
    @level2type = N'COLUMN', @level2name = N'service_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Seat category that may use the service',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'service_category',
    @level2type = N'COLUMN', @level2name = N'category';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'One request for a service. Used to refuse a second First Class Service on the same ticket.',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'service_request';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Primary key; shown to the customer as the request number',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'service_request',
    @level2type = N'COLUMN', @level2name = N'request_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Customer who asked; references customer',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'service_request',
    @level2type = N'COLUMN', @level2name = N'customer_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Service asked for; references service',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'service_request',
    @level2type = N'COLUMN', @level2name = N'service_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Ticket for seat services; NULL for membership services (optional foreign key)',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'service_request',
    @level2type = N'COLUMN', @level2name = N'ticket_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'When it was requested; seat services only in the first 15 minutes of the show (B06)',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'service_request',
    @level2type = N'COLUMN', @level2name = N'requested_at';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'A concession stand or a food delivery service (R04).',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'food_provider';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Primary key, for example FP001',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'food_provider',
    @level2type = N'COLUMN', @level2name = N'provider_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'CONCESSION = pick up at the stand; DELIVERY = brought to the seat, parking space or pickup point',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'food_provider',
    @level2type = N'COLUMN', @level2name = N'fulfillment_type';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Provider name shown to customers',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'food_provider',
    @level2type = N'COLUMN', @level2name = N'display_name';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Where a concession stand is; empty string for delivery services',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'food_provider',
    @level2type = N'COLUMN', @level2name = N'location';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Link table: the food providers serving each theater (B05).',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'theater_food_provider';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'References theater',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'theater_food_provider',
    @level2type = N'COLUMN', @level2name = N'theater_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'References food_provider',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'theater_food_provider',
    @level2type = N'COLUMN', @level2name = N'provider_id';
GO
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'One item on a food provider''s menu. Food orders are not stored.',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'menu_item';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'References food_provider',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'menu_item',
    @level2type = N'COLUMN', @level2name = N'provider_id';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Item shown on the menu',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'menu_item',
    @level2type = N'COLUMN', @level2name = N'item_name';
EXEC sys.sp_addextendedproperty @name = N'MS_Description', @value = N'Price before any member discount',
    @level0type = N'SCHEMA', @level0name = N'dbo', @level1type = N'TABLE', @level1name = N'menu_item',
    @level2type = N'COLUMN', @level2name = N'price';
GO
