import { Link, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext";

export function Navbar() {
  const { member, logout } = useAuth();
  const navigate = useNavigate();

  function handleLogout() {
    logout();
    navigate("/");
  }

  return (
    <header className="navbar">
      <Link to="/" className="navbar-brand">
        Tiny Second-hand
      </Link>
      <nav className="navbar-links">
        <Link to="/products">상품</Link>
        {member && <Link to="/cart">장바구니</Link>}
        {member && <Link to="/orders">주문내역</Link>}
        {member?.role === "ADMIN" && <Link to="/admin/products">상품관리</Link>}
      </nav>
      <div className="navbar-auth">
        {member ? (
          <>
            <Link to="/me">
              {member.name}님 ({member.gradeName})
            </Link>
            <button type="button" onClick={handleLogout}>
              로그아웃
            </button>
          </>
        ) : (
          <>
            <Link to="/login">로그인</Link>
            <Link to="/signup">회원가입</Link>
          </>
        )}
      </div>
    </header>
  );
}
