from flask import Blueprint, render_template
from app.models.models import Product

main_bp = Blueprint('main', __name__)


@main_bp.route('/')
def index():
    latest_products = Product.query.order_by(Product.id.desc()).limit(8).all()
    return render_template('index.html', products=latest_products)
