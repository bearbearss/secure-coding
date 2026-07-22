def register(client, email='user1@test.com', password='Passw0rd!!'):
    return client.post('/auth/register', data={
        'email': email, 'password': password, 'confirm_password': password,
        'name': '테스터', 'phone': '01012345678', 'address': '서울시 강남구',
    }, follow_redirects=True)


def login(client, email='user1@test.com', password='Passw0rd!!'):
    return client.post('/auth/login', data={'email': email, 'password': password}, follow_redirects=True)


def test_register_and_login(client):
    resp = register(client)
    assert resp.status_code == 200
    resp = login(client)
    assert '로그아웃' in resp.get_data(as_text=True)


def test_weak_password_rejected(client):
    resp = client.post('/auth/register', data={
        'email': 'weak@test.com', 'password': '12345678', 'confirm_password': '12345678',
        'name': '테스터', 'phone': '01012345678', 'address': '서울시',
    }, follow_redirects=True)
    # 약한 비밀번호(특수문자/영문 없음)는 폼 검증에서 걸려 회원가입 페이지에 머무름
    assert '비밀번호' in resp.get_data(as_text=True)
    from app.models.models import User
    assert User.query.filter_by(email='weak@test.com').first() is None


def test_duplicate_email_rejected(client):
    register(client, email='dup@test.com')
    resp = register(client, email='dup@test.com')
    assert '이미 가입된 이메일' in resp.get_data(as_text=True)


def test_wrong_password_generic_error(client):
    register(client, email='u2@test.com')
    resp = client.post('/auth/login', data={'email': 'u2@test.com', 'password': 'WrongPass1!'}, follow_redirects=True)
    assert '올바르지 않습니다' in resp.get_data(as_text=True)


def test_nonexistent_user_same_error_message(client):
    """존재하지 않는 계정과 잘못된 비밀번호 모두 동일한 에러 메시지 -> user enumeration 방지"""
    resp = client.post('/auth/login', data={'email': 'nouser@test.com', 'password': 'whatever1!'}, follow_redirects=True)
    assert '올바르지 않습니다' in resp.get_data(as_text=True)


def test_password_hash_not_plaintext(client):
    register(client, email='hash@test.com', password='Passw0rd!!')
    from app.models.models import User
    user = User.query.filter_by(email='hash@test.com').first()
    assert user.password_hash != 'Passw0rd!!'
    assert user.password_hash.startswith('$2b$')  # bcrypt 해시 형식


def test_login_rate_limited(client):
    """5회 초과 로그인 시도 시 429 (brute-force 방지)"""
    for _ in range(5):
        client.post('/auth/login', data={'email': 'x@test.com', 'password': 'wrong'})
    resp = client.post('/auth/login', data={'email': 'x@test.com', 'password': 'wrong'})
    assert resp.status_code == 429
