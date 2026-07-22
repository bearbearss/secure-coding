import os
import tempfile
import pytest

os.environ.setdefault('SECRET_KEY', 'test-secret-key-not-for-production')

from app import create_app, db as _db
from app.models.models import MembershipGrade, Category, Product, ProductOption


class TestConfig:
    SECRET_KEY = 'test-secret-key-not-for-production'
    SQLALCHEMY_DATABASE_URI = 'sqlite:///:memory:'
    SQLALCHEMY_TRACK_MODIFICATIONS = False
    WTF_CSRF_ENABLED = False  # 테스트 편의상 비활성화 (실제 운영에서는 항상 True)
    MAX_CONTENT_LENGTH = 5 * 1024 * 1024
    UPLOAD_FOLDER = tempfile.mkdtemp()
    ALLOWED_EXTENSIONS = {'png', 'jpg', 'jpeg', 'webp'}
    SESSION_COOKIE_HTTPONLY = True
    SESSION_COOKIE_SAMESITE = 'Lax'
    SESSION_COOKIE_SECURE = False
    PERMANENT_SESSION_LIFETIME = 1800


@pytest.fixture
def app():
    app = create_app(config_object=TestConfig)
    with app.app_context():
        _db.create_all()

        _db.session.add_all([
            MembershipGrade(name='일반', discount_rate=0.0),
            MembershipGrade(name='실버', discount_rate=0.05),
            MembershipGrade(name='골드', discount_rate=0.10),
        ])
        cat = Category(name='상의')
        _db.session.add(cat)
        _db.session.flush()

        product = Product(
            product_code='TS-0001', name='테스트 티셔츠', base_price=10000,
            manufacturer='TestBrand', description='설명', category_id=cat.id,
        )
        _db.session.add(product)
        _db.session.flush()

        option = ProductOption(product_id=product.id, size='M', color='Black', stock_quantity=5)
        _db.session.add(option)
        _db.session.commit()

        yield app
        _db.session.remove()
        _db.drop_all()


@pytest.fixture
def client(app):
    return app.test_client()
