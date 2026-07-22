from app.models.models import ProductOption, CartItem, Order


def register_login(client, email):
    password = 'Passw0rd!!'
    client.post('/auth/register', data={
        'email': email, 'password': password, 'confirm_password': password,
        'name': '테스터', 'phone': '01012345678', 'address': '서울시 강남구',
    })
    client.post('/auth/login', data={'email': email, 'password': password})


def test_add_to_cart_and_checkout_decrements_stock(app, client):
    register_login(client, 'buyer@test.com')
    with app.app_context():
        option = ProductOption.query.first()
        option_id = option.id

    client.post('/cart/add', data={'product_option_id': option_id, 'quantity': 2}, follow_redirects=True)

    resp = client.post('/orders/checkout', data={
        'recipient_name': '홍길동', 'phone': '01099998888', 'zipcode': '12345',
        'address_detail': '서울시 어딘가', 'payment_method': 'CARD',
    }, follow_redirects=True)
    assert resp.status_code == 200

    with app.app_context():
        option = ProductOption.query.get(option_id)
        assert option.stock_quantity == 3  # 5 - 2


def test_cannot_order_more_than_stock(app, client):
    register_login(client, 'overbuy@test.com')
    with app.app_context():
        option_id = ProductOption.query.first().id

    resp = client.post('/cart/add', data={'product_option_id': option_id, 'quantity': 999}, follow_redirects=True)
    assert '재고가 부족합니다' in resp.get_data(as_text=True)
    with app.app_context():
        # 재고(5)보다 많은 수량(999) 요청 시 장바구니에 아예 담기지 않아야 함
        assert CartItem.query.count() == 0


def test_idor_cannot_delete_others_cart_item(app, client):
    register_login(client, 'victim@test.com')
    with app.app_context():
        option_id = ProductOption.query.first().id
    client.post('/cart/add', data={'product_option_id': option_id, 'quantity': 1})
    with app.app_context():
        item = CartItem.query.first()
        item_id = item.id
    client.get('/auth/logout')

    register_login(client, 'attacker@test.com')
    resp = client.post(f'/cart/remove/{item_id}', follow_redirects=False)
    assert resp.status_code == 403  # 타인의 장바구니 아이템 삭제 시도 -> 차단


def test_idor_cannot_view_others_order(app, client):
    register_login(client, 'owner@test.com')
    with app.app_context():
        option_id = ProductOption.query.first().id
    client.post('/cart/add', data={'product_option_id': option_id, 'quantity': 1})
    client.post('/orders/checkout', data={
        'recipient_name': '홍길동', 'phone': '01099998888', 'zipcode': '12345',
        'address_detail': '서울시', 'payment_method': 'CARD',
    })
    with app.app_context():
        order_id = Order.query.first().id
    client.get('/auth/logout')

    register_login(client, 'stranger@test.com')
    resp = client.get(f'/orders/{order_id}')
    assert resp.status_code == 403  # 타인의 주문 상세 열람 시도 -> 차단


def test_login_required_for_cart(client):
    resp = client.get('/cart/', follow_redirects=False)
    assert resp.status_code == 302  # 로그인 안 하면 로그인 페이지로 리다이렉트
