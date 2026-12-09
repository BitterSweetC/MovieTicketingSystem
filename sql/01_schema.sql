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
DROP TABLE IF EXISTS dbo.food_order_history;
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

CREATE TABLE dbo.movie_genre (
    movie_id nvarchar(40) NOT NULL,
    genre    nvarchar(50) NOT NULL,
    CONSTRAINT pk_movie_genre PRIMARY KEY CLUSTERED (movie_id, genre),
    CONSTRAINT fk_movie_genre_movie_id FOREIGN KEY (movie_id) REFERENCES dbo.movie (movie_id)
);
CREATE NONCLUSTERED INDEX idx_movie_genre_genre ON dbo.movie_genre (genre);
GO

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

CREATE TABLE dbo.parking_space (
    space_id nvarchar(40) NOT NULL,
    area_id  nvarchar(40) NOT NULL,
    label    nvarchar(20) NOT NULL CONSTRAINT df_parking_space_label DEFAULT '',
    CONSTRAINT pk_parking_space PRIMARY KEY CLUSTERED (space_id),
    CONSTRAINT fk_parking_space_area_id FOREIGN KEY (area_id) REFERENCES dbo.screening_area (area_id),
    CONSTRAINT uq_parking_space_label UNIQUE NONCLUSTERED (area_id, label)
);
GO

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

CREATE TABLE dbo.booking_show (
    booking_id nvarchar(40) NOT NULL,
    show_id    nvarchar(40) NOT NULL,
    CONSTRAINT pk_booking_show PRIMARY KEY CLUSTERED (booking_id, show_id),
    CONSTRAINT fk_booking_show_booking_id FOREIGN KEY (booking_id) REFERENCES dbo.booking (booking_id),
    CONSTRAINT fk_booking_show_show_id FOREIGN KEY (show_id) REFERENCES dbo.movie_show (show_id)
);
CREATE NONCLUSTERED INDEX idx_booking_show_show_id ON dbo.booking_show (show_id);
GO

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

CREATE TABLE dbo.service_category (
    service_id nvarchar(40) NOT NULL,
    category   varchar(10)  NOT NULL,
    CONSTRAINT pk_service_category PRIMARY KEY CLUSTERED (service_id, category),
    CONSTRAINT fk_service_category_service_id FOREIGN KEY (service_id) REFERENCES dbo.service (service_id),
    CONSTRAINT ck_service_category_category CHECK (category IN ('BASIC', 'ENHANCED', 'LUXURY'))
);
GO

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

CREATE TABLE dbo.food_provider (
    provider_id      nvarchar(40)  NOT NULL,
    fulfillment_type varchar(10)   NOT NULL CONSTRAINT df_food_provider_fulfillment_type DEFAULT '',
    display_name     nvarchar(100) NOT NULL CONSTRAINT df_food_provider_display_name DEFAULT '',
    location         nvarchar(200) NOT NULL CONSTRAINT df_food_provider_location DEFAULT '',
    CONSTRAINT pk_food_provider PRIMARY KEY CLUSTERED (provider_id),
    CONSTRAINT ck_food_provider_fulfillment_type CHECK (fulfillment_type IN ('CONCESSION', 'DELIVERY'))
);
GO

CREATE TABLE dbo.theater_food_provider (
    theater_id  nvarchar(40) NOT NULL,
    provider_id nvarchar(40) NOT NULL,
    CONSTRAINT pk_theater_food_provider PRIMARY KEY CLUSTERED (theater_id, provider_id),
    CONSTRAINT fk_theater_food_provider_theater_id FOREIGN KEY (theater_id) REFERENCES dbo.theater (theater_id),
    CONSTRAINT fk_theater_food_provider_provider_id FOREIGN KEY (provider_id) REFERENCES dbo.food_provider (provider_id)
);
CREATE NONCLUSTERED INDEX idx_theater_food_provider_provider_id ON dbo.theater_food_provider (provider_id);
GO

CREATE TABLE dbo.menu_item (
    provider_id nvarchar(40)  NOT NULL,
    item_name   nvarchar(100) NOT NULL,
    price       decimal(10,2) NOT NULL CONSTRAINT df_menu_item_price DEFAULT 0,
    CONSTRAINT pk_menu_item PRIMARY KEY CLUSTERED (provider_id, item_name),
    CONSTRAINT fk_menu_item_provider_id FOREIGN KEY (provider_id) REFERENCES dbo.food_provider (provider_id),
    CONSTRAINT ck_menu_item_price CHECK (price >= 0)
);
GO
