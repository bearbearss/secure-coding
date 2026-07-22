from datetime import datetime
from flask_login import UserMixin
from sqlalchemy import CheckConstraint, UniqueConstraint
from app import db


# ---------- 1. 회원 관리 ----------

class MembershipGrade(db.Model):
    """회원 등급 (1:N - 하나의 등급에 여러 회원)"""
    __tablename__ = 'membership_grades'

    id = db.Column(db.Integer, primary_key=True)
    name = db.Column(db.String(20), unique=True, nullable=False)  # 일반/실버/골드
    discount_rate = db.Column(db.Float, nullable=False, default=0.0)  # 0.0 ~ 1.0

    users = db.relationship('User', backref='grade', lazy=True)


class User(UserMixin, db.Model):
    __tablename__ = 'users'

    id = db.Column(db.Integer, primary_key=True)
    # [설계] 이메일을 논리적 식별자(Primary Key)로 요구했지만,
    # 내부 FK 참조 성능/변경 용이성을 위해 surrogate key(id)를 실제 PK로 쓰고
    # email에는 unique + not null 제약으로 식별자 역할을 보장 (대리키 패턴)
    email = db.Column(db.String(255), unique=True, nullable=False, index=True)
    password_hash = db.Column(db.String(255), nullable=False)
    name = db.Column(db.String(50), nullable=False)
    phone = db.Column(db.String(20), nullable=False)
    address = db.Column(db.String(255), nullable=False)

    grade_id = db.Column(db.Integer, db.ForeignKey('membership_grades.id'), nullable=False)
    total_purchase_amount = db.Column(db.Integer, nullable=False, default=0)

    created_at = db.Column(db.DateTime, default=datetime.utcnow)

    cart_items = db.relationship('CartItem', backref='user', lazy=True, cascade='all, delete-orphan')
    orders = db.relationship('Order', backref='user', lazy=True)
    reviews = db.relationship('Review', backref='user', lazy=True)


class CartItem(db.Model):
    __tablename__ = 'cart_items'

    id = db.Column(db.Integer, primary_key=True)
    user_id = db.Column(db.Integer, db.ForeignKey('users.id'), nullable=False)
    product_option_id = db.Column(db.Integer, db.ForeignKey('product_options.id'), nullable=False)
    quantity = db.Column(db.Integer, nullable=False, default=1)
    added_at = db.Column(db.DateTime, default=datetime.utcnow)

    __table_args__ = (
        CheckConstraint('quantity > 0', name='ck_cart_quantity_positive'),
    )

    product_option = db.relationship('ProductOption')


# ---------- 2. 상품 및 재고 관리 ----------

class Category(db.Model):
    """대분류-소분류 계층 구조 (자기참조)"""
    __tablename__ = 'categories'

    id = db.Column(db.Integer, primary_key=True)
    name = db.Column(db.String(50), nullable=False)
    parent_id = db.Column(db.Integer, db.ForeignKey('categories.id'), nullable=True)

    children = db.relationship('Category', backref=db.backref('parent', remote_side=[id]))


class Product(db.Model):
    __tablename__ = 'products'

    id = db.Column(db.Integer, primary_key=True)
    product_code = db.Column(db.String(50), unique=True, nullable=False, index=True)
    name = db.Column(db.String(200), nullable=False)
    base_price = db.Column(db.Integer, nullable=False)
    manufacturer = db.Column(db.String(100))
    description = db.Column(db.Text)

    category_id = db.Column(db.Integer, db.ForeignKey('categories.id'), nullable=False)
    category = db.relationship('Category')

    options = db.relationship('ProductOption', backref='product', lazy=True, cascade='all, delete-orphan')

    __table_args__ = (
        CheckConstraint('base_price >= 0', name='ck_product_price_nonneg'),
    )


class ProductOption(db.Model):
    """[상품코드-사이즈-색상] 조합별 옵션 + 독립 재고 (다치 종속성 해소)"""
    __tablename__ = 'product_options'

    id = db.Column(db.Integer, primary_key=True)  # 대리키
    product_id = db.Column(db.Integer, db.ForeignKey('products.id'), nullable=False)
    size = db.Column(db.String(10), nullable=False)   # S, M, L
    color = db.Column(db.String(30), nullable=False)  # Black, White ...
    stock_quantity = db.Column(db.Integer, nullable=False, default=0)

    __table_args__ = (
        # 복합 유니크 제약: 상품코드(product_id)-사이즈-색상 조합은 유일해야 함
        UniqueConstraint('product_id', 'size', 'color', name='uq_product_size_color'),
        CheckConstraint('stock_quantity >= 0', name='ck_stock_nonneg'),
    )


# ---------- 3. 주문 및 결제 관리 ----------

class Order(db.Model):
    __tablename__ = 'orders'

    id = db.Column(db.Integer, primary_key=True)
    user_id = db.Column(db.Integer, db.ForeignKey('users.id'), nullable=False)
    order_date = db.Column(db.DateTime, default=datetime.utcnow)
    status = db.Column(db.String(20), nullable=False, default='PENDING')  # PENDING/PAID/SHIPPED/CANCELLED

    order_details = db.relationship('OrderDetail', backref='order', lazy=True, cascade='all, delete-orphan')
    payment = db.relationship('Payment', backref='order', uselist=False, cascade='all, delete-orphan')  # 1:1
    shipping_address = db.relationship('ShippingAddress', backref='order', uselist=False, cascade='all, delete-orphan')  # 1:1


class OrderDetail(db.Model):
    """주문-상품 M:N 관계 해소 엔티티. 주문 당시 가격을 스냅샷으로 저장"""
    __tablename__ = 'order_details'

    id = db.Column(db.Integer, primary_key=True)
    order_id = db.Column(db.Integer, db.ForeignKey('orders.id'), nullable=False)
    product_option_id = db.Column(db.Integer, db.ForeignKey('product_options.id'), nullable=False)
    quantity = db.Column(db.Integer, nullable=False)
    price_at_order = db.Column(db.Integer, nullable=False)  # 주문 당시 결제 가격(할인 적용 후 단가)

    product_option = db.relationship('ProductOption')
    review = db.relationship('Review', backref='order_detail', uselist=False)

    __table_args__ = (
        CheckConstraint('quantity > 0', name='ck_orderdetail_quantity_positive'),
    )


class Payment(db.Model):
    """주문과 1:1 관계"""
    __tablename__ = 'payments'

    id = db.Column(db.Integer, primary_key=True)
    order_id = db.Column(db.Integer, db.ForeignKey('orders.id'), unique=True, nullable=False)
    payment_number = db.Column(db.String(64), unique=True, nullable=False, index=True)
    method = db.Column(db.String(30), nullable=False)  # 신용카드 / 간편결제 등
    amount = db.Column(db.Integer, nullable=False)
    paid_at = db.Column(db.DateTime, default=datetime.utcnow)


class ShippingAddress(db.Model):
    """주문 시점의 배송지 스냅샷 (회원 주소와 분리하여 이력 유지)"""
    __tablename__ = 'shipping_addresses'

    id = db.Column(db.Integer, primary_key=True)
    order_id = db.Column(db.Integer, db.ForeignKey('orders.id'), unique=True, nullable=False)
    recipient_name = db.Column(db.String(50), nullable=False)
    phone = db.Column(db.String(20), nullable=False)
    zipcode = db.Column(db.String(10), nullable=False)
    address_detail = db.Column(db.String(255), nullable=False)


# ---------- 4. 리뷰 및 평점 ----------

class Review(db.Model):
    __tablename__ = 'reviews'

    id = db.Column(db.Integer, primary_key=True)
    user_id = db.Column(db.Integer, db.ForeignKey('users.id'), nullable=False)
    # 실구매 인증: 리뷰는 반드시 특정 주문상세(구매 이력)에 연결됨. 1주문상세당 리뷰 1개
    order_detail_id = db.Column(db.Integer, db.ForeignKey('order_details.id'), unique=True, nullable=False)
    product_option_id = db.Column(db.Integer, db.ForeignKey('product_options.id'), nullable=False)

    rating = db.Column(db.Integer, nullable=False)
    content = db.Column(db.Text)
    photo_path = db.Column(db.String(255), nullable=True)  # 착용 사진 (검증된 파일명만 저장)
    created_at = db.Column(db.DateTime, default=datetime.utcnow)

    product_option = db.relationship('ProductOption')

    __table_args__ = (
        CheckConstraint('rating >= 1 AND rating <= 5', name='ck_review_rating_range'),
    )
