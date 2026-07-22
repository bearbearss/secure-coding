import os
import uuid
from flask import Blueprint, render_template, redirect, url_for, flash, current_app, abort
from flask_login import login_required, current_user
from werkzeug.utils import secure_filename

from app import db
from app.forms import ReviewForm
from app.models.models import OrderDetail, Order, Review

review_bp = Blueprint('review', __name__)


def _allowed_file(filename):
    ext = filename.rsplit('.', 1)[-1].lower() if '.' in filename else ''
    return ext in current_app.config['ALLOWED_EXTENSIONS']


@review_bp.route('/create/<int:order_detail_id>', methods=['GET', 'POST'])
@login_required
def create(order_detail_id):
    order_detail = OrderDetail.query.get_or_404(order_detail_id)
    order = Order.query.get(order_detail.order_id)

    # [보안] 실구매 인증: 본인의 결제완료(PAID) 주문상세인지 검증하지 않으면
    # 타인의 주문상세 ID를 URL로 넣어 임의로 리뷰를 작성할 수 있는 취약점 발생
    if order.user_id != current_user.id:
        abort(403)
    if order.status != 'PAID':
        flash('결제가 완료된 상품만 리뷰를 작성할 수 있습니다.', 'error')
        return redirect(url_for('order.detail', order_id=order.id))
    if order_detail.review is not None:
        flash('이미 리뷰를 작성한 상품입니다.', 'error')
        return redirect(url_for('order.detail', order_id=order.id))

    form = ReviewForm(order_detail_id=order_detail_id)
    if form.validate_on_submit():
        photo_path = None
        file = form.photo.data
        if file and file.filename:
            if not _allowed_file(file.filename):
                flash('허용되지 않는 파일 형식입니다.', 'error')
                return render_template('review/create.html', form=form, order_detail=order_detail)

            # [보안] 사용자가 올린 원본 파일명을 그대로 저장하지 않음
            # (경로 조작/파일명 충돌/악성 확장자 위장 방지 - UUID로 완전히 새 이름 생성)
            ext = secure_filename(file.filename).rsplit('.', 1)[-1].lower()
            new_filename = f"{uuid.uuid4().hex}.{ext}"
            save_path = os.path.join(current_app.config['UPLOAD_FOLDER'], new_filename)
            file.save(save_path)
            photo_path = new_filename

        review = Review(
            user_id=current_user.id,
            order_detail_id=order_detail.id,
            product_option_id=order_detail.product_option_id,
            rating=form.rating.data,
            content=form.content.data.strip(),
            photo_path=photo_path,
        )
        db.session.add(review)
        db.session.commit()
        flash('리뷰가 등록되었습니다.', 'success')
        return redirect(url_for('product.detail', product_id=order_detail.product_option.product_id))

    return render_template('review/create.html', form=form, order_detail=order_detail)
