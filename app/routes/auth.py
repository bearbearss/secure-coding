import bcrypt
from flask import Blueprint, render_template, redirect, url_for, flash, request
from flask_login import login_user, logout_user, login_required, current_user

from app import db, limiter
from app.forms import RegisterForm, LoginForm
from app.models.models import User, MembershipGrade

auth_bp = Blueprint('auth', __name__)


@auth_bp.route('/register', methods=['GET', 'POST'])
def register():
    if current_user.is_authenticated:
        return redirect(url_for('main.index'))

    form = RegisterForm()
    if form.validate_on_submit():
        # [보안] 이메일 중복 체크는 반드시 서버에서 재확인 (클라이언트 검증만 믿지 않음)
        existing = User.query.filter_by(email=form.email.data.lower().strip()).first()
        if existing:
            flash('이미 가입된 이메일입니다.', 'error')
            return render_template('auth/register.html', form=form)

        # [보안] bcrypt로 salt 포함 해싱. 평문/약한 해시(MD5,SHA1) 저장 금지
        pw_hash = bcrypt.hashpw(form.password.data.encode('utf-8'), bcrypt.gensalt())

        default_grade = MembershipGrade.query.filter_by(name='일반').first()

        user = User(
            email=form.email.data.lower().strip(),
            password_hash=pw_hash.decode('utf-8'),
            name=form.name.data.strip(),
            phone=form.phone.data.strip(),
            address=form.address.data.strip(),
            grade_id=default_grade.id,
        )
        db.session.add(user)
        db.session.commit()
        flash('회원가입이 완료되었습니다. 로그인해주세요.', 'success')
        return redirect(url_for('auth.login'))

    return render_template('auth/register.html', form=form)


@auth_bp.route('/login', methods=['GET', 'POST'])
@limiter.limit("5 per minute")  # [보안] 로그인 무차별 대입 공격(brute-force) 방지
def login():
    if current_user.is_authenticated:
        return redirect(url_for('main.index'))

    form = LoginForm()
    if form.validate_on_submit():
        user = User.query.filter_by(email=form.email.data.lower().strip()).first()

        # [보안] 사용자 존재 여부와 무관하게 동일한 오류 메시지 사용
        # (이메일 존재 여부를 노출하는 User Enumeration 취약점 방지)
        if user and bcrypt.checkpw(form.password.data.encode('utf-8'), user.password_hash.encode('utf-8')):
            login_user(user)
            flash('로그인되었습니다.', 'success')
            next_page = request.args.get('next')
            # [보안] Open Redirect 방지: next 파라미터가 내부 상대경로인지 검증
            if next_page and next_page.startswith('/'):
                return redirect(next_page)
            return redirect(url_for('main.index'))

        flash('이메일 또는 비밀번호가 올바르지 않습니다.', 'error')

    return render_template('auth/login.html', form=form)


@auth_bp.route('/logout')
@login_required
def logout():
    logout_user()
    flash('로그아웃되었습니다.', 'success')
    return redirect(url_for('main.index'))
