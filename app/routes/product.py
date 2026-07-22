from flask import Blueprint, render_template, request, abort
from sqlalchemy import func

from app.models.models import Product, Category, ProductOption, Review

product_bp = Blueprint('product', __name__)


@product_bp.route('/')
def list_products():
    category_id = request.args.get('category_id', type=int)  # [보안] type=int로 강제 캐스팅 -> 인젝션 문자열 원천 차단
    query = Product.query
    if category_id:
        query = query.filter_by(category_id=category_id)

    page = request.args.get('page', 1, type=int)
    products = query.order_by(Product.id.desc()).paginate(page=page, per_page=12, error_out=False)
    categories = Category.query.filter_by(parent_id=None).all()
    return render_template('product/list.html', products=products, categories=categories)


@product_bp.route('/<int:product_id>')
def detail(product_id):
    # [보안] get_or_404: ORM 파라미터 바인딩 사용, 존재하지 않으면 404 (정보 노출 최소화)
    product = Product.query.get_or_404(product_id)
    options = ProductOption.query.filter_by(product_id=product.id).all()

    avg_rating = (
        Review.query.join(ProductOption)
        .filter(ProductOption.product_id == product.id)
        .with_entities(func.avg(Review.rating)).scalar()
    )
    reviews = (
        Review.query.join(ProductOption)
        .filter(ProductOption.product_id == product.id)
        .order_by(Review.created_at.desc()).all()
    )

    return render_template(
        'product/detail.html',
        product=product, options=options,
        avg_rating=round(avg_rating, 1) if avg_rating else None,
        reviews=reviews,
    )
