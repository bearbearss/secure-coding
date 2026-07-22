-- Tiny Second-hand Shopping Platform - initial schema

CREATE TABLE grade (
    id                    BIGINT       NOT NULL AUTO_INCREMENT,
    name                  VARCHAR(20)  NOT NULL,
    discount_rate         DECIMAL(5,2) NOT NULL,
    min_purchase_amount   BIGINT       NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uq_grade_name UNIQUE (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE member (
    email                   VARCHAR(255) NOT NULL,
    password                VARCHAR(255) NOT NULL,
    name                    VARCHAR(50)  NOT NULL,
    phone                   VARCHAR(20)  NOT NULL,
    postcode                VARCHAR(10)  NULL,
    address                 VARCHAR(255) NULL,
    address_detail          VARCHAR(255) NULL,
    grade_id                BIGINT       NOT NULL,
    total_purchase_amount   BIGINT       NOT NULL DEFAULT 0,
    role                    VARCHAR(20)  NOT NULL DEFAULT 'USER',
    failed_login_attempts   INT          NOT NULL DEFAULT 0,
    lock_until              DATETIME     NULL,
    created_at              DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (email),
    CONSTRAINT fk_member_grade FOREIGN KEY (grade_id) REFERENCES grade (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE category (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    name       VARCHAR(50) NOT NULL,
    parent_id  BIGINT      NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_category_parent FOREIGN KEY (parent_id) REFERENCES category (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE product (
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    product_code    VARCHAR(50)  NOT NULL,
    name            VARCHAR(200) NOT NULL,
    base_price      BIGINT       NOT NULL,
    manufacturer    VARCHAR(100) NULL,
    description     TEXT         NULL,
    category_id     BIGINT       NOT NULL,
    created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_product_code UNIQUE (product_code),
    CONSTRAINT fk_product_category FOREIGN KEY (category_id) REFERENCES category (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE product_option (
    id              BIGINT      NOT NULL AUTO_INCREMENT,
    product_id      BIGINT      NOT NULL,
    size            VARCHAR(10) NOT NULL,
    color           VARCHAR(20) NOT NULL,
    stock_quantity  INT         NOT NULL DEFAULT 0,
    version         BIGINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uq_product_option UNIQUE (product_id, size, color),
    CONSTRAINT fk_option_product FOREIGN KEY (product_id) REFERENCES product (id),
    CONSTRAINT chk_option_stock_nonneg CHECK (stock_quantity >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE cart_item (
    id                  BIGINT   NOT NULL AUTO_INCREMENT,
    member_email        VARCHAR(255) NOT NULL,
    product_option_id   BIGINT   NOT NULL,
    quantity            INT      NOT NULL,
    added_at            DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_cart_member_option UNIQUE (member_email, product_option_id),
    CONSTRAINT fk_cart_member FOREIGN KEY (member_email) REFERENCES member (email),
    CONSTRAINT fk_cart_option FOREIGN KEY (product_option_id) REFERENCES product_option (id),
    CONSTRAINT chk_cart_quantity_positive CHECK (quantity > 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE orders (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    member_email   VARCHAR(255) NOT NULL,
    status         VARCHAR(20)  NOT NULL,
    total_amount   BIGINT       NOT NULL,
    order_date     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_order_member FOREIGN KEY (member_email) REFERENCES member (email)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE order_item (
    id                  BIGINT NOT NULL AUTO_INCREMENT,
    order_id            BIGINT NOT NULL,
    product_option_id   BIGINT NOT NULL,
    quantity            INT    NOT NULL,
    price_at_order      BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_order_item_order FOREIGN KEY (order_id) REFERENCES orders (id),
    CONSTRAINT fk_order_item_option FOREIGN KEY (product_option_id) REFERENCES product_option (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE payment (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    payment_number   VARCHAR(64)  NOT NULL,
    order_id         BIGINT       NOT NULL,
    method           VARCHAR(30)  NOT NULL,
    amount           BIGINT       NOT NULL,
    paid_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_payment_number UNIQUE (payment_number),
    CONSTRAINT uq_payment_order UNIQUE (order_id),
    CONSTRAINT fk_payment_order FOREIGN KEY (order_id) REFERENCES orders (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE shipping_info (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    order_id          BIGINT       NOT NULL,
    recipient_name    VARCHAR(50)  NOT NULL,
    recipient_phone   VARCHAR(20)  NOT NULL,
    postcode          VARCHAR(10)  NOT NULL,
    address           VARCHAR(255) NOT NULL,
    address_detail    VARCHAR(255) NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_shipping_order UNIQUE (order_id),
    CONSTRAINT fk_shipping_order FOREIGN KEY (order_id) REFERENCES orders (id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE review (
    id                  BIGINT       NOT NULL AUTO_INCREMENT,
    order_item_id       BIGINT       NOT NULL,
    member_email        VARCHAR(255) NOT NULL,
    product_option_id   BIGINT       NOT NULL,
    rating              TINYINT      NOT NULL,
    content             TEXT         NULL,
    photo_url           VARCHAR(500) NULL,
    created_at          DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_review_order_item UNIQUE (order_item_id),
    CONSTRAINT fk_review_order_item FOREIGN KEY (order_item_id) REFERENCES order_item (id),
    CONSTRAINT fk_review_member FOREIGN KEY (member_email) REFERENCES member (email),
    CONSTRAINT fk_review_option FOREIGN KEY (product_option_id) REFERENCES product_option (id),
    CONSTRAINT chk_review_rating CHECK (rating BETWEEN 1 AND 5)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE INDEX idx_product_category ON product (category_id);
CREATE INDEX idx_option_product ON product_option (product_id);
CREATE INDEX idx_cart_member ON cart_item (member_email);
CREATE INDEX idx_order_member ON orders (member_email);
CREATE INDEX idx_order_item_order ON order_item (order_id);
CREATE INDEX idx_review_option ON review (product_option_id);
