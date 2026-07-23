import { useEffect, useState } from "react";
import { useNavigate, useParams } from "react-router-dom";
import { fetchProductDetail } from "../api/products";
import { fetchProductReviews } from "../api/reviews";
import { addToCart } from "../api/cart";
import { extractErrorMessage } from "../api/client";
import { useAuth } from "../context/AuthContext";
import type { ProductDetailResponse, ReviewResponse } from "../api/types";

export function ProductDetailPage() {
  const { id } = useParams();
  const productId = Number(id);
  const navigate = useNavigate();
  const { member } = useAuth();

  const [product, setProduct] = useState<ProductDetailResponse | null>(null);
  const [reviews, setReviews] = useState<ReviewResponse[]>([]);
  const [selectedOptionId, setSelectedOptionId] = useState<number | null>(null);
  const [quantity, setQuantity] = useState(1);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    fetchProductDetail(productId).then((data) => {
      setProduct(data);
      setSelectedOptionId(data.options[0]?.id ?? null);
    });
    fetchProductReviews(productId).then((page) => setReviews(page.content));
  }, [productId]);

  async function handleAddToCart() {
    setError(null);
    setMessage(null);
    if (!member) {
      navigate("/login");
      return;
    }
    if (!selectedOptionId) return;
    try {
      await addToCart(selectedOptionId, quantity);
      setMessage("장바구니에 담았습니다.");
    } catch (err) {
      setError(extractErrorMessage(err, "장바구니 담기에 실패했습니다."));
    }
  }

  if (!product) return <p>불러오는 중...</p>;

  const selectedOption = product.options.find((o) => o.id === selectedOptionId);

  return (
    <div className="product-detail-page">
      <h1>{product.name}</h1>
      <p className="product-detail-meta">
        {product.categoryName} · {product.manufacturer}
      </p>
      <p className="product-detail-price">{product.basePrice.toLocaleString()}원</p>
      <p>{product.description}</p>

      <div className="product-options">
        <label>
          옵션 선택
          <select
            value={selectedOptionId ?? ""}
            onChange={(e) => setSelectedOptionId(Number(e.target.value))}
          >
            {product.options.map((o) => (
              <option key={o.id} value={o.id} disabled={o.stockQuantity === 0}>
                {o.size} / {o.color} (재고 {o.stockQuantity})
              </option>
            ))}
          </select>
        </label>
        <label>
          수량
          <input
            type="number"
            min={1}
            max={selectedOption?.stockQuantity ?? 1}
            value={quantity}
            onChange={(e) => setQuantity(Number(e.target.value))}
          />
        </label>
        <button type="button" onClick={handleAddToCart} disabled={!selectedOption || selectedOption.stockQuantity === 0}>
          장바구니 담기
        </button>
      </div>
      {message && <p className="form-info">{message}</p>}
      {error && <p className="form-error">{error}</p>}

      <section className="review-section">
        <h2>
          리뷰 {product.reviewCount > 0 ? `(${product.reviewCount}건, 평균 ${product.averageRating?.toFixed(1)}점)` : "(0건)"}
        </h2>
        {reviews.length === 0 && <p>아직 등록된 리뷰가 없습니다.</p>}
        <ul className="review-list">
          {reviews.map((r) => (
            <li key={r.id} className="review-item">
              <div className="review-item-header">
                <strong>{r.reviewerName}</strong>
                <span>{"★".repeat(r.rating)}{"☆".repeat(5 - r.rating)}</span>
              </div>
              {r.content && <p>{r.content}</p>}
              {r.photoUrl && (
                <img
                  src={`${import.meta.env.VITE_API_BASE_URL ?? "http://localhost:8080"}${r.photoUrl}`}
                  alt="리뷰 사진"
                  className="review-photo"
                />
              )}
            </li>
          ))}
        </ul>
      </section>
    </div>
  );
}
