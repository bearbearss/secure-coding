import os
from dotenv import load_dotenv

basedir = os.path.abspath(os.path.dirname(__file__))
load_dotenv(os.path.join(basedir, '.env'))


class Config:
    # [보안] SECRET_KEY를 코드에 하드코딩하지 않고 환경변수에서 로드
    # .env 파일이 없거나 SECRET_KEY 미설정 시 앱이 뜨지 않도록 강제 (기본값 방지)
    SECRET_KEY = os.environ.get('SECRET_KEY')
    if not SECRET_KEY:
        raise RuntimeError(
            "SECRET_KEY 환경변수가 설정되지 않았습니다. .env 파일을 확인하세요. "
            "(.env.example 참고)"
        )

    _default_sqlite_path = os.path.join(basedir, 'instance', 'shop.db')
    _db_url = os.environ.get('DATABASE_URL', f"sqlite:///{_default_sqlite_path}")
    # [안정성] sqlite 상대경로는 실행 위치에 따라 다르게 해석되는 문제가 있어
    # 항상 프로젝트 루트 기준 절대경로로 변환
    if _db_url.startswith('sqlite:///') and not _db_url.startswith('sqlite:////'):
        rel_path = _db_url.replace('sqlite:///', '', 1)
        if not os.path.isabs(rel_path):
            _db_url = f"sqlite:///{os.path.join(basedir, rel_path)}"
    SQLALCHEMY_DATABASE_URI = _db_url
    SQLALCHEMY_TRACK_MODIFICATIONS = False

    # [보안] 업로드 파일 크기 제한 (DoS / 대용량 업로드 공격 방지) - 5MB
    MAX_CONTENT_LENGTH = 5 * 1024 * 1024

    UPLOAD_FOLDER = os.path.join(basedir, 'app', 'static', 'uploads')
    ALLOWED_EXTENSIONS = {'png', 'jpg', 'jpeg', 'webp'}

    # [보안] 세션 쿠키 보호 (XSS를 통한 쿠키 탈취 방지, CSRF 방지 보조)
    SESSION_COOKIE_HTTPONLY = True
    SESSION_COOKIE_SAMESITE = 'Lax'
    # 운영환경(HTTPS)에서는 반드시 True로 설정 (개발 환경은 .env로 제어)
    SESSION_COOKIE_SECURE = os.environ.get('SESSION_COOKIE_SECURE', 'False') == 'True'
    PERMANENT_SESSION_LIFETIME = 1800  # 30분 세션 만료

    WTF_CSRF_ENABLED = True
    WTF_CSRF_TIME_LIMIT = 3600
