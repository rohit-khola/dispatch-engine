CREATE TABLE users (
                       id UUID PRIMARY KEY,

                       name VARCHAR(100) NOT NULL,
                       email VARCHAR(255) NOT NULL UNIQUE,
                       password_hash VARCHAR(255) NOT NULL,

                       role VARCHAR(20) NOT NULL
                           CHECK (role IN (
                                           'CUSTOMER',
                                           'RESTAURANT',
                                           'RIDER',
                                           'ADMIN'
                               )),

                       created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TABLE restaurants (
                             id UUID PRIMARY KEY,

                             user_id UUID NOT NULL UNIQUE
                                 REFERENCES users(id),

                             name VARCHAR(150) NOT NULL,

                             latitude DOUBLE PRECISION NOT NULL
                                 CHECK (latitude BETWEEN -90 AND 90),

                             longitude DOUBLE PRECISION NOT NULL
                                 CHECK (longitude BETWEEN -180 AND 180),

                             created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE TABLE riders (
                        id UUID PRIMARY KEY,

                        user_id UUID NOT NULL UNIQUE
                            REFERENCES users(id),

                        capacity INTEGER NOT NULL DEFAULT 2,

                        active_orders INTEGER NOT NULL DEFAULT 0,

                        reserved_slots INTEGER NOT NULL DEFAULT 0,

                        created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                        CONSTRAINT valid_rider_capacity
                            CHECK (
                                capacity > 0
                                    AND active_orders >= 0
                                    AND reserved_slots >= 0
                                    AND active_orders + reserved_slots <= capacity
                                )
);
CREATE TABLE orders (
                        id UUID PRIMARY KEY,

                        customer_id UUID NOT NULL
                            REFERENCES users(id),

                        restaurant_id UUID NOT NULL
                            REFERENCES restaurants(id),

                        rider_id UUID
                            REFERENCES riders(id),

                        status VARCHAR(20) NOT NULL DEFAULT 'PLACED'
                            CHECK (status IN (
                                              'PLACED',
                                              'ACCEPTED',
                                              'READY',
                                              'PICKED_UP',
                                              'DELIVERED',
                                              'CANCELLED'
                                )),

                        payment_status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
                            CHECK (payment_status IN (
                                                      'PENDING',
                                                      'PAID'
                                )),

                        total NUMERIC(12, 2) NOT NULL
                            CHECK (total >= 0),

                        delivery_latitude DOUBLE PRECISION NOT NULL
                            CHECK (delivery_latitude BETWEEN -90 AND 90),

                        delivery_longitude DOUBLE PRECISION NOT NULL
                            CHECK (delivery_longitude BETWEEN -180 AND 180),

                        idempotency_key VARCHAR(255) NOT NULL,

                        request_hash VARCHAR(64) NOT NULL,

                        created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                        updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                        CONSTRAINT unique_customer_request
                            UNIQUE (customer_id, idempotency_key)
);
CREATE TABLE order_items (
                             id UUID PRIMARY KEY,

                             order_id UUID NOT NULL
                                 REFERENCES orders(id),

                             name VARCHAR(150) NOT NULL,

                             quantity INTEGER NOT NULL
                                 CHECK (quantity > 0),

                             unit_price NUMERIC(12, 2) NOT NULL
                                 CHECK (unit_price >= 0)
);
CREATE TABLE dispatch_offers (
                                 id UUID PRIMARY KEY,

                                 order_id UUID NOT NULL
                                     REFERENCES orders(id),

                                 rider_id UUID NOT NULL
                                     REFERENCES riders(id),

                                 status VARCHAR(20) NOT NULL DEFAULT 'PENDING'
                                     CHECK (status IN (
                                                       'PENDING',
                                                       'ACCEPTED',
                                                       'EXPIRED',
                                                       'REJECTED'
                                         )),

                                 created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                 expires_at TIMESTAMPTZ NOT NULL,

                                 accepted_at TIMESTAMPTZ,

                                 CONSTRAINT valid_offer_expiry
                                     CHECK (expires_at > created_at)
);
CREATE UNIQUE INDEX unique_pending_offer_per_order
    ON dispatch_offers(order_id)
    WHERE status = 'PENDING';


CREATE UNIQUE INDEX unique_accepted_offer_per_order
    ON dispatch_offers(order_id)
    WHERE status = 'ACCEPTED';

CREATE TABLE payment_events (
                                event_id VARCHAR(255) PRIMARY KEY,

                                order_id UUID NOT NULL
                                    REFERENCES orders(id),

                                event_type VARCHAR(100) NOT NULL,

                                amount NUMERIC(12, 2) NOT NULL
                                    CHECK (amount >= 0),

                                received_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE outbox_events (
                               id UUID PRIMARY KEY,

                               aggregate_id UUID NOT NULL,

                               event_type VARCHAR(100) NOT NULL,

                               payload JSONB NOT NULL,

                               created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                               published_at TIMESTAMPTZ,

                               retry_count INTEGER NOT NULL DEFAULT 0
                                   CHECK (retry_count >= 0)
);

CREATE INDEX idx_orders_customer
    ON orders(customer_id);

CREATE INDEX idx_orders_restaurant_status
    ON orders(restaurant_id, status);

CREATE INDEX idx_orders_rider_status
    ON orders(rider_id, status);

CREATE INDEX idx_orders_ready
    ON orders(created_at)
    WHERE status = 'READY' AND rider_id IS NULL;

CREATE INDEX idx_order_items_order
    ON order_items(order_id);

CREATE INDEX idx_offers_rider_status
    ON dispatch_offers(rider_id, status);

CREATE INDEX idx_offers_expiry
    ON dispatch_offers(expires_at)
    WHERE status = 'PENDING';

CREATE INDEX idx_payment_events_order
    ON payment_events(order_id);

CREATE INDEX idx_outbox_unpublished
    ON outbox_events(created_at)
    WHERE published_at IS NULL;

