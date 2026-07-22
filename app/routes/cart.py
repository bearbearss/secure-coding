from flask import Blueprint, render_template, redirect, url_for, flash, request, abort
from flask_login import login_required, current_user

from app import db
from app.models.models import CartItem, ProductOption

cart_bp = Blueprint('cart', __name__)


@cart_bp.route('/')
@login_required
def view_cart():
    items = CartItem.query.filter_by(user_id=current_user.id).all()
    return render_template('cart/view.html', items=items)


@cart_bp.route('/add', methods=['POST'])
@login_required
def add_to_cart():
    option_id = request.form.get('product_option_id', type=int)
    quantity = request.form.get('quantity', 1, type=int)

    if not option_id or quantity is None or quantity < 1:
        flash('잘못된 요청입니다.', 'error')
        return redirect(request.referrer or url_for('product.list_products'))

    option = ProductOption.query.get_or_404(option_id)

    if quantity > option.stock_quantity:
        flash('재고가 부족합니다.', 'error')
        return redirect(url_for('product.detail', product_id=option.product_id))

    existing = CartItem.query.filter_by(user_id=current_user.id, product_option_id=option_id).first()
    if existing:
        existing.quantity = min(existing.quantity + quantity, option.stock_quantity)
    else:
        db.session.add(CartItem(user_id=current_user.id, product_option_id=option_id, quantity=quantity))

    db.session.commit()
    flash('장바구니에 담았습니다.', 'success')
    return redirect(url_for('product.detail', product_id=option.product_id))


@cart_bp.route('/remove/<int:item_id>', methods=['POST'])
@login_required
def remove_from_cart(item_id):
    item = CartItem.query.get_or_404(item_id)

    # [보안] IDOR(Insecure Direct Object Reference) 방지:
    # URL의 item_id만 믿지 않고 실제 소유자(current_user)와 일치하는지 반드시 검증
    if item.user_id != current_user.id:
        abort(403)

    db.session.delete(item)
    db.session.commit()
    flash('삭제되었습니다.', 'success')
    return redirect(url_for('cart.view_cart'))
