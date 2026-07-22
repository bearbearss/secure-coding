from app import create_app, db

app = create_app()

if __name__ == '__main__':
    with app.app_context():
        db.create_all()
    # [보안] debug=True는 운영환경에서 절대 사용 금지 (디버거를 통한 임의 코드 실행 취약점)
    # 개발 시에도 필요할 때만 FLASK_DEBUG 환경변수로 제어
    import os
    debug_mode = os.environ.get('FLASK_DEBUG', '0') == '1'
    app.run(debug=debug_mode, host='127.0.0.1', port=5000)
