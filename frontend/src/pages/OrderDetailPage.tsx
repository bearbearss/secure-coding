import { useEffect, useState } from "react";
import { useParams } from "react-router-dom";
import { fetchOrderDetail } from "../api/orders";
import { createReview } from "../api/reviews";
import { extractErrorMessage } from "../api/client";
import type { OrderResponse } from "../api/types";

export function OrderDetailPage() {
  const { id } = useParams();
  const orderId = Number(id);
  const [order, setOrder] = useState<OrderResponse | null>(null);
  const [error, setError] = useState<string | null>(null);

  function load() {
    fetchOrderDetail(orderId).then(setOrder);
  }

  useEffect(load, [orderId]);

  if (!order) return <p>불러오는 중...</p>;

  return (
    <div className="order-detail-page">
      <h1>주문 #{order.id}</h1>
      <p>주문일시: {new Date(order.orderDate).toLocaleString()}</p>
      <p>상태: {order.status}</p>
      <p>총 결제금액: {order.totalAmount.toLocaleString()}원</p>

      {order.payment && (
        <section>
          <h2>결제정보</h2>
          <p>결제번호: {order.payment.paymentNumber}</p>
          <p>결제수단: {order.payment.method}</p>
        </section>
      )}

      <section>
        <h2>배송지</h2>
        <p>
          {order.shippingInfo.recipientName} ({order.shippingInfo.recipientPhone})
        </p>
        <p>
          [{order.shippingInfo.postcode}] {order.shippingInfo.address} {order.shippingInfo.addressDetail}
        </p>
      </section>

      <section>
        <h2>주문상품</h2>
        {error && <p className="form-error">{error}</p>}
        <ul className="order-item-list">
          {order.items.map((item) => (
            <OrderItemRow key={item.id} item={item} onReviewed={load} onError={setError} />
          ))}
        </ul>
      </section>
    </div>
  );
}

function OrderItemRow({
  item,
  onReviewed,
  onError,
}: {
  item: OrderResponse["items"][number];
  onReviewed: () => void;
  onError: (msg: string) => void;
}) {
  const [showForm, setShowForm] = useState(false);
  const [rating, setRating] = useState(5);
  const [content, setContent] = useState("");
  const [photo, setPhoto] = useState<File | null>(null);
  const [submitting, setSubmitting] = useState(false);

  async function handleSubmit() {
    setSubmitting(true);
    onError("");
    try {
      await createReview(item.id, rating, content, photo);
      setShowForm(false);
      onReviewed();
    } catch (err) {
      onError(extractErrorMessage(err, "리뷰 작성에 실패했습니다."));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <li className="order-item-row">
      <div>
        {item.productName} ({item.size}/{item.color}) x {item.quantity}
      </div>
      <div>{item.subtotal.toLocaleString()}원</div>
      {item.reviewed ? (
        <span className="review-done-badge">리뷰 작성 완료</span>
      ) : showForm ? (
        <div className="review-form">
          <select value={rating} onChange={(e) => setRating(Number(e.target.value))}>
            {[5, 4, 3, 2, 1].map((n) => (
              <option key={n} value={n}>
                {"★".repeat(n)}
              </option>
            ))}
          </select>
          <textarea value={content} onChange={(e) => setContent(e.target.value)} placeholder="리뷰 내용" />
          <input type="file" accept="image/jpeg,image/png,image/webp" onChange={(e) => setPhoto(e.target.files?.[0] ?? null)} />
          <button type="button" onClick={handleSubmit} disabled={submitting}>
            등록
          </button>
        </div>
      ) : (
        <button type="button" onClick={() => setShowForm(true)}>
          리뷰 작성
        </button>
      )}
    </li>
  );
}
