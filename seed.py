"""초기 데이터 생성 스크립트. 사용법: python seed.py"""
from app import create_app, db
from app.models.models import MembershipGrade, Category, Product, ProductOption

app = create_app()

with app.app_context():
    db.create_all()

    if not MembershipGrade.query.first():
        db.session.add_all([
            MembershipGrade(name='일반', discount_rate=0.0),
            MembershipGrade(name='실버', discount_rate=0.05),
            MembershipGrade(name='골드', discount_rate=0.10),
        ])
        db.session.commit()
        print('회원 등급 생성 완료')

    if not Category.query.first():
        top = Category(name='상의')
        db.session.add(top)
        db.session.flush()
        db.session.add_all([
            Category(name='티셔츠', parent_id=top.id),
            Category(name='셔츠', parent_id=top.id),
        ])

        bottom = Category(name='하의')
        db.session.add(bottom)
        db.session.flush()
        db.session.add_all([
            Category(name='청바지', parent_id=bottom.id),
            Category(name='슬랙스', parent_id=bottom.id),
        ])

        outer = Category(name='아우터')
        db.session.add(outer)
        db.session.flush()
        db.session.add(Category(name='자켓', parent_id=outer.id))

        db.session.commit()
        print('카테고리 생성 완료')

    if not Product.query.first():
        tshirt_cat = Category.query.filter_by(name='티셔츠').first()
        jacket_cat = Category.query.filter_by(name='자켓').first()

        p1 = Product(
            product_code='TS-0001', name='베이직 반팔 티셔츠', base_price=15000,
            manufacturer='TinyBrand', description='순면 100% 기본 반팔티',
            category_id=tshirt_cat.id,
        )
        p2 = Product(
            product_code='JK-0001', name='캐주얼 자켓', base_price=59000,
            manufacturer='TinyBrand', description='사계절용 캐주얼 자켓',
            category_id=jacket_cat.id,
        )
        db.session.add_all([p1, p2])
        db.session.flush()

        for size in ['S', 'M', 'L']:
            for color in ['Black', 'White']:
                db.session.add(ProductOption(product_id=p1.id, size=size, color=color, stock_quantity=20))
                db.session.add(ProductOption(product_id=p2.id, size=size, color=color, stock_quantity=10))

        db.session.commit()
        print('샘플 상품 생성 완료')

    print('시드 완료')
