import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { fetchMyOrders } from "../api/orders";
import type { OrderSummaryResponse } from "../api/types";

export function OrderHistoryPage() {
  const [orders, setOrders] = useState<OrderSummaryResponse[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    fetchMyOrders()
      .then((page) => setOrders(page.content))
      .finally(() => setLoading(false));
  }, []);

  if (loading) return <p>불러오는 중...</p>;

  return (
    <div className="order-history-page">
      <h1>주문내역</h1>
      {orders.length === 0 && <p>주문 내역이 없습니다.</p>}
      <ul className="order-summary-list">
        {orders.map((o) => (
          <li key={o.id}>
            <Link to={`/orders/${o.id}`}>
              <span>주문 #{o.id}</span>
              <span>{new Date(o.orderDate).toLocaleString()}</span>
              <span>{o.itemCount}개 상품</span>
              <span>{o.totalAmount.toLocaleString()}원</span>
              <span className={`order-status order-status-${o.status.toLowerCase()}`}>{o.status}</span>
            </Link>
          </li>
        ))}
      </ul>
    </div>
  );
}
