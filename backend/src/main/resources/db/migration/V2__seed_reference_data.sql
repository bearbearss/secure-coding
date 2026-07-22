-- 회원 등급 (구매 누적금액 기준)
INSERT INTO grade (name, discount_rate, min_purchase_amount) VALUES
    ('일반', 0.00, 0),
    ('실버', 3.00, 100000),
    ('골드', 5.00, 500000);

-- 카테고리 (대분류 -> 소분류)
INSERT INTO category (id, name, parent_id) VALUES
    (1, '상의', NULL),
    (2, '하의', NULL),
    (3, '아우터', NULL);

INSERT INTO category (id, name, parent_id) VALUES
    (11, '티셔츠', 1),
    (12, '셔츠', 1),
    (21, '청바지', 2),
    (22, '슬랙스', 2),
    (31, '자켓', 3),
    (32, '코트', 3);
