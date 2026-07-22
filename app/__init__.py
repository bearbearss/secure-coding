import os
from flask import Flask
from flask_sqlalchemy import SQLAlchemy
from flask_login import LoginManager
from flask_wtf import CSRFProtect
from flask_limiter import Limiter
from flask_limiter.util import get_remote_address
from flask_talisman import Talisman

db = SQLAlchemy()
login_manager = LoginManager()
csrf = CSRFProtect()
limiter = Limiter(key_func=get_remote_address, default_limits=["200 per hour"])


def create_app(config_object='config.Config'):
    app = Flask(__name__)
    app.config.from_object(config_object)

    os.makedirs(os.path.join(app.instance_path), exist_ok=True)
    os.makedirs(app.config['UPLOAD_FOLDER'], exist_ok=True)

    db.init_app(app)
    login_manager.init_app(app)
    login_manager.login_view = 'auth.login'
    login_manager.session_protection = 'strong'  # [보안] 세션 하이재킹 탐지 강화
    csrf.init_app(app)  # [보안] 모든 POST/PUT/DELETE 폼에 CSRF 토큰 강제
    limiter.init_app(app)  # [보안] 무차별 대입 공격(brute-force) 방지용 rate limit

    # [보안] 보안 HTTP 응답 헤더 자동 적용 (X-Frame-Options, CSP, X-Content-Type-Options 등)
    # force_https는 개발환경(HTTP)에서만 False로 둠 (.env로 제어되는 값과 별개로 로컬 편의를 위해 비활성)
    Talisman(
        app,
        force_https=False,
        content_security_policy={
            'default-src': "'self'",
            'img-src': "'self' data:",
            'style-src': "'self' 'unsafe-inline'",
        },
        session_cookie_secure=app.config['SESSION_COOKIE_SECURE'],
    )

    from app.models.models import User

    @login_manager.user_loader
    def load_user(user_id):
        return User.query.get(int(user_id))

    from app.routes.auth import auth_bp
    from app.routes.product import product_bp
    from app.routes.cart import cart_bp
    from app.routes.order import order_bp
    from app.routes.review import review_bp
    from app.routes.main import main_bp

    app.register_blueprint(main_bp)
    app.register_blueprint(auth_bp, url_prefix='/auth')
    app.register_blueprint(product_bp, url_prefix='/products')
    app.register_blueprint(cart_bp, url_prefix='/cart')
    app.register_blueprint(order_bp, url_prefix='/orders')
    app.register_blueprint(review_bp, url_prefix='/reviews')

    @app.after_request
    def set_secure_headers(resp):
        # [보안] MIME 스니핑 방지 (Talisman이 대부분 처리하지만 명시적으로 재확인)
        resp.headers['X-Content-Type-Options'] = 'nosniff'
        return resp

    return app
