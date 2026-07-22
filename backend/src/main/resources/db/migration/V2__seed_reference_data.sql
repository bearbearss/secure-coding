-- 회원 등급 (구매 누적금액 기준)
INSERT INTO grade (name, discount_rate, min_purchase_amount) VALUES
    ('일반', 0.00, 0),
    ('실버', 3.00, 100000),
    ('골드', 5.00, 500000);

-- 카테고리 (대분류 -> 소분류)
-- id를 직접 지정하지 않는다: 명시적 PK를 심으면 AUTO_INCREMENT 카운터가 갱신되지 않는 DB(H2 등)에서
-- 이후 애플리케이션이 생성하는 행과 기본키가 충돌할 수 있다. 자식 카테고리는 이름으로 부모를 조회해 연결한다.
INSERT INTO category (name, parent_id) VALUES
    ('상의', NULL),
    ('하의', NULL),
    ('아우터', NULL);

INSERT INTO category (name, parent_id) SELECT '티셔츠', id FROM category WHERE name = '상의';
INSERT INTO category (name, parent_id) SELECT '셔츠', id FROM category WHERE name = '상의';
INSERT INTO category (name, parent_id) SELECT '청바지', id FROM category WHERE name = '하의';
INSERT INTO category (name, parent_id) SELECT '슬랙스', id FROM category WHERE name = '하의';
INSERT INTO category (name, parent_id) SELECT '자켓', id FROM category WHERE name = '아우터';
INSERT INTO category (name, parent_id) SELECT '코트', id FROM category WHERE name = '아우터';
