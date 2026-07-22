from flask_wtf import FlaskForm
from flask_wtf.file import FileField, FileAllowed, FileSize
from wtforms import (
    StringField, PasswordField, IntegerField, SelectField, TextAreaField,
    SubmitField, DecimalField
)
from wtforms.validators import (
    DataRequired, Email, Length, EqualTo, NumberRange, Regexp, ValidationError
)


class RegisterForm(FlaskForm):
    email = StringField('이메일', validators=[DataRequired(), Email(), Length(max=255)])
    password = PasswordField('비밀번호', validators=[
        DataRequired(),
        Length(min=10, message='비밀번호는 최소 10자 이상이어야 합니다.'),
        # [보안] 비밀번호 복잡도 강제: 영문+숫자+특수문자 조합 (무차별 대입/사전 공격 대응)
        Regexp(
            r'^(?=.*[A-Za-z])(?=.*\d)(?=.*[^A-Za-z0-9]).+$',
            message='비밀번호는 영문, 숫자, 특수문자를 모두 포함해야 합니다.'
        )
    ])
    confirm_password = PasswordField('비밀번호 확인', validators=[
        DataRequired(), EqualTo('password', message='비밀번호가 일치하지 않습니다.')
    ])
    name = StringField('이름', validators=[DataRequired(), Length(max=50)])
    phone = StringField('전화번호', validators=[
        DataRequired(), Regexp(r'^\d{9,11}$', message='숫자만 9~11자리로 입력하세요.')
    ])
    address = StringField('배송지 주소', validators=[DataRequired(), Length(max=255)])
    submit = SubmitField('회원가입')


class LoginForm(FlaskForm):
    email = StringField('이메일', validators=[DataRequired(), Email()])
    password = PasswordField('비밀번호', validators=[DataRequired()])
    submit = SubmitField('로그인')


class AddToCartForm(FlaskForm):
    product_option_id = IntegerField('옵션', validators=[DataRequired()])
    quantity = IntegerField('수량', validators=[DataRequired(), NumberRange(min=1, max=99)])
    submit = SubmitField('장바구니 담기')


class CheckoutForm(FlaskForm):
    recipient_name = StringField('수취인 이름', validators=[DataRequired(), Length(max=50)])
    phone = StringField('연락처', validators=[DataRequired(), Regexp(r'^\d{9,11}$')])
    zipcode = StringField('우편번호', validators=[DataRequired(), Regexp(r'^\d{5}$')])
    address_detail = StringField('상세주소', validators=[DataRequired(), Length(max=255)])
    payment_method = SelectField('결제 수단', choices=[
        ('CARD', '신용카드'), ('EASY_PAY', '간편결제')
    ], validators=[DataRequired()])
    submit = SubmitField('결제하기')


class ReviewForm(FlaskForm):
    order_detail_id = IntegerField('주문상세', validators=[DataRequired()])
    rating = IntegerField('별점', validators=[DataRequired(), NumberRange(min=1, max=5)])
    content = TextAreaField('리뷰 내용', validators=[DataRequired(), Length(max=2000)])
    # [보안] 확장자 화이트리스트 + 용량 제한(2MB)으로 악성 파일 업로드 방지
    photo = FileField('착용 사진', validators=[
        FileAllowed(['jpg', 'jpeg', 'png', 'webp'], '이미지 파일(jpg/jpeg/png/webp)만 업로드 가능합니다.'),
        FileSize(max_size=2 * 1024 * 1024, message='2MB 이하 파일만 업로드 가능합니다.')
    ])
    submit = SubmitField('리뷰 등록')
