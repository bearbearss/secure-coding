import uuid
from flask import Blueprint, render_template, redirect, url_for, flash, abort
from flask_login import login_required, current_user

from app import db
from app.forms import CheckoutForm
from app.models.models import (
    CartItem, ProductOption, Order, OrderDetail, Payment, ShippingAddress, MembershipGrade
)

order_bp = Blueprint('order', __name__)


@order_bp.route('/checkout', methods=['GET', 'POST'])
@login_required
def checkout():
    cart_items = CartItem.query.filter_by(user_id=current_user.id).all()
    if not cart_items:
        flash('장바구니가 비어 있습니다.', 'error')
        return redirect(url_for('cart.view_cart'))

    form = CheckoutForm()
    if form.validate_on_submit():
        try:
            # [보안] 재고 차감 시 race condition 방지:
            # 동시 결제 요청으로 재고가 음수가 되는 것을 막기 위해 행 잠금(SELECT ... FOR UPDATE) 사용
            order = Order(user_id=current_user.id, status='PENDING')
            db.session.add(order)
            db.session.flush()  # order.id 확보

            total_amount = 0
            grade = MembershipGrade.query.get(current_user.grade_id)
            discount = grade.discount_rate if grade else 0.0

            for item in cart_items:
                option = (
                    ProductOption.query.filter_by(id=item.product_option_id)
                    .with_for_update()
                    .first()
                )
                if option is None or option.stock_quantity < item.quantity:
                    raise ValueError(f'옵션(ID:{item.product_option_id})의 재고가 부족합니다.')

                unit_price = round(option.product.base_price * (1 - discount))
                option.stock_quantity -= item.quantity  # 재고 차감

                db.session.add(OrderDetail(
                    order_id=order.id,
                    product_option_id=option.id,
                    quantity=item.quantity,
                    price_at_order=unit_price,
                ))
                total_amount += unit_price * item.quantity

            db.session.add(ShippingAddress(
                order_id=order.id,
                recipient_name=form.recipient_name.data.strip(),
                phone=form.phone.data.strip(),
                zipcode=form.zipcode.data.strip(),
                address_detail=form.address_detail.data.strip(),
            ))

            # [보안] 결제번호는 추측 불가능한 UUID로 생성 (순차 정수 ID 사용 시 결제내역 추측/열람 위험)
            db.session.add(Payment(
                order_id=order.id,
                payment_number=str(uuid.uuid4()),
                method=form.payment_method.data,
                amount=total_amount,
                paid_at=db.func.now(),
            ))

            order.status = 'PAID'
            current_user.total_purchase_amount += total_amount
            _update_membership_grade(current_user)

            for item in cart_items:
                db.session.delete(item)

            db.session.commit()
            flash('주문이 완료되었습니다.', 'success')
            return redirect(url_for('order.detail', order_id=order.id))

        except ValueError as e:
            db.session.rollback()
            flash(str(e), 'error')
            return redirect(url_for('cart.view_cart'))

    return render_template('order/checkout.html', form=form, cart_items=cart_items)


def _update_membership_grade(user):
    """구매 누적 금액에 따라 등급 자동 승급"""
    if user.total_purchase_amount >= 1_000_000:
        grade_name = '골드'
    elif user.total_purchase_amount >= 300_000:
        grade_name = '실버'
    else:
        grade_name = '일반'
    grade = MembershipGrade.query.filter_by(name=grade_name).first()
    if grade:
        user.grade_id = grade.id


@order_bp.route('/')
@login_required
def history():
    orders = Order.query.filter_by(user_id=current_user.id).order_by(Order.order_date.desc()).all()
    return render_template('order/history.html', orders=orders)


@order_bp.route('/<int:order_id>')
@login_required
def detail(order_id):
    order = Order.query.get_or_404(order_id)
    # [보안] IDOR 방지: 본인 주문이 아니면 열람 불가 (관리자 기능은 별도 권한 체계 필요 - 확장 시 role 추가)
    if order.user_id != current_user.id:
        abort(403)
    return render_template('order/detail.html', order=order)
