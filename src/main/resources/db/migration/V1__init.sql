CREATE TABLE events (
    id         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       text        NOT NULL,
    venue_name text        NOT NULL,
    starts_at  timestamptz NOT NULL
);

CREATE TABLE reservations (
    id          bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_id    bigint      NOT NULL REFERENCES events (id),
    customer_id text        NOT NULL,
    status      text        NOT NULL CHECK (status IN ('PENDING', 'CONFIRMED', 'CANCELLED', 'EXPIRED')),
    expires_at  timestamptz NOT NULL,
    total_cents bigint      NOT NULL CHECK (total_cents >= 0)
);

CREATE TABLE seats (
    id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_id        bigint  NOT NULL REFERENCES events (id),
    section         text    NOT NULL,
    row_number      integer NOT NULL CHECK (row_number > 0),
    seat_number     integer NOT NULL CHECK (seat_number > 0),
    price_cents     bigint  NOT NULL CHECK (price_cents >= 0),
    status          text    NOT NULL CHECK (status IN ('AVAILABLE', 'HELD', 'SOLD')),
    reservation_id  bigint REFERENCES reservations (id),
    hold_expires_at timestamptz,
    version         bigint  NOT NULL DEFAULT 0,
    UNIQUE (event_id, section, row_number, seat_number)
);

CREATE INDEX seats_expiring_holds ON seats (hold_expires_at) WHERE status = 'HELD';

CREATE TABLE reservation_seats (
    reservation_id bigint NOT NULL REFERENCES reservations (id),
    seat_id        bigint NOT NULL REFERENCES seats (id),
    price_cents    bigint NOT NULL CHECK (price_cents >= 0),
    PRIMARY KEY (reservation_id, seat_id)
);

CREATE TABLE tickets (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    seat_id        bigint NOT NULL REFERENCES seats (id),
    reservation_id bigint NOT NULL REFERENCES reservations (id),
    cancelled_at   timestamptz
);

-- Last line of defence against selling a seat twice.
CREATE UNIQUE INDEX tickets_one_active_per_seat ON tickets (seat_id) WHERE cancelled_at IS NULL;

CREATE TABLE payments (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reservation_id bigint      NOT NULL REFERENCES reservations (id),
    amount_cents   bigint      NOT NULL CHECK (amount_cents >= 0),
    status         text        NOT NULL CHECK (status IN ('PENDING', 'SUCCEEDED', 'FAILED', 'REFUNDED')),
    created_at     timestamptz NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX payments_one_active_per_reservation ON payments (reservation_id)
    WHERE status IN ('PENDING', 'SUCCEEDED');

CREATE TABLE idempotency_keys (
    customer_id     text        NOT NULL,
    key             text        NOT NULL,
    request_hash    text        NOT NULL,
    response_status integer,
    response_body   text,
    created_at      timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (customer_id, key)
);
