import io
from app.models.models import ProductOption, OrderDetail


def register_login(client, email):
    password = 'Passw0rd!!'
    client.post('/auth/register', data={
        'email': email, 'password': password, 'confirm_password': password,
        'name': '테스터', 'phone': '01012345678', 'address': '서울시 강남구',
    })
    client.post('/auth/login', data={'email': email, 'password': password})


def _purchase(app, client, email):
    register_login(client, email)
    with app.app_context():
        option_id = ProductOption.query.first().id
    client.post('/cart/add', data={'product_option_id': option_id, 'quantity': 1})
    client.post('/orders/checkout', data={
        'recipient_name': '홍길동', 'phone': '01099998888', 'zipcode': '12345',
        'address_detail': '서울시', 'payment_method': 'CARD',
    })
    with app.app_context():
        return OrderDetail.query.first().id


def test_cannot_review_without_purchase(app, client):
    register_login(client, 'noreviewer@test.com')
    with app.app_context():
        option_id = ProductOption.query.first().id
    # 구매하지 않은 상태에서 존재하지 않는 order_detail_id로 접근
    resp = client.get('/reviews/create/9999')
    assert resp.status_code == 404


def test_cannot_review_others_purchase(app, client):
    od_id = _purchase(app, client, 'purchaser@test.com')
    client.get('/auth/logout')

    register_login(client, 'nonpurchaser@test.com')
    resp = client.get(f'/reviews/create/{od_id}')
    assert resp.status_code == 403  # 타인의 구매 이력으로 리뷰 작성 시도 차단


def test_malicious_file_extension_rejected(app, client):
    od_id = _purchase(app, client, 'reviewer1@test.com')
    data = {
        'rating': 5, 'content': '좋아요',
        'photo': (io.BytesIO(b"<?php system($_GET['c']); ?>"), 'shell.php'),
    }
    resp = client.post(f'/reviews/create/{od_id}', data=data, content_type='multipart/form-data', follow_redirects=True)
    # php 등 실행 파일 확장자는 업로드 거부
    assert '허용되지 않는' in resp.get_data(as_text=True) or resp.status_code == 200
    from app.models.models import Review
    review = Review.query.filter_by(order_detail_id=od_id).first()
    assert review is None


def test_duplicate_review_blocked(app, client):
    od_id = _purchase(app, client, 'reviewer2@test.com')
    data = {'rating': 5, 'content': '좋아요'}
    client.post(f'/reviews/create/{od_id}', data=data, content_type='multipart/form-data', follow_redirects=True)
    resp = client.post(f'/reviews/create/{od_id}', data=data, content_type='multipart/form-data', follow_redirects=True)
    assert '이미 리뷰를 작성한' in resp.get_data(as_text=True)
