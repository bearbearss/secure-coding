import { useState, type FormEvent } from "react";
import { useNavigate, Link } from "react-router-dom";
import { signup } from "../api/auth";
import { extractErrorMessage } from "../api/client";

export function SignupPage() {
  const navigate = useNavigate();
  const [form, setForm] = useState({
    email: "",
    password: "",
    name: "",
    phone: "",
    postcode: "",
    address: "",
    addressDetail: "",
  });
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  function update(field: keyof typeof form) {
    return (e: React.ChangeEvent<HTMLInputElement>) => setForm((prev) => ({ ...prev, [field]: e.target.value }));
  }

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await signup(form);
      navigate("/login", { state: { justSignedUp: true } });
    } catch (err) {
      setError(extractErrorMessage(err, "회원가입에 실패했습니다."));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="form-page">
      <h1>회원가입</h1>
      <form onSubmit={handleSubmit} className="stacked-form">
        <label>
          이메일
          <input type="email" required value={form.email} onChange={update("email")} />
        </label>
        <label>
          비밀번호 (영문+숫자 8자 이상)
          <input type="password" required value={form.password} onChange={update("password")} />
        </label>
        <label>
          이름
          <input required value={form.name} onChange={update("name")} />
        </label>
        <label>
          휴대전화
          <input required placeholder="010-1234-5678" value={form.phone} onChange={update("phone")} />
        </label>
        <label>
          우편번호
          <input value={form.postcode} onChange={update("postcode")} />
        </label>
        <label>
          주소
          <input value={form.address} onChange={update("address")} />
        </label>
        <label>
          상세주소
          <input value={form.addressDetail} onChange={update("addressDetail")} />
        </label>
        {error && <p className="form-error">{error}</p>}
        <button type="submit" disabled={submitting}>
          {submitting ? "가입 중..." : "가입하기"}
        </button>
      </form>
      <p>
        이미 계정이 있으신가요? <Link to="/login">로그인</Link>
      </p>
    </div>
  );
}
