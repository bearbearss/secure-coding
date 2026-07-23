import { Link } from "react-router-dom";

export function HomePage() {
  return (
    <div className="home-page">
      <h1>Tiny Second-hand Shopping Platform</h1>
      <p>중고 의류를 사고파는 작은 쇼핑 플랫폼입니다.</p>
      <Link to="/products" className="cta-button">
        상품 둘러보기
      </Link>
    </div>
  );
}
