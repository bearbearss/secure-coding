import { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { fetchCart, removeCartItem, updateCartQuantity } from "../api/cart";
import type { CartItemResponse } from "../api/types";
import { extractErrorMessage } from "../api/client";

export function CartPage() {
  const navigate = useNavigate();
  const [items, setItems] = useState<CartItemResponse[]>([]);
  const [selected, setSelected] = useState<Set<number>>(new Set());
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  function load() {
    setLoading(true);
    fetchCart()
      .then((data) => {
        setItems(data);
        setSelected(new Set(data.map((i) => i.id)));
      })
      .finally(() => setLoading(false));
  }

  useEffect(load, []);

  function toggle(id: number) {
    setSelected((prev) => {
      const next = new Set(prev);
      if (next.has(id)) next.delete(id);
      else next.add(id);
      return next;
    });
  }

  async function handleQuantityChange(id: number, quantity: number) {
    if (quantity < 1) return;
    setError(null);
    try {
      await updateCartQuantity(id, quantity);
      load();
    } catch (err) {
      setError(extractErrorMessage(err, "수량 변경에 실패했습니다."));
    }
  }

  async function handleRemove(id: number) {
    await removeCartItem(id);
    load();
  }

  function handleCheckout() {
    const cartItemIds = items.filter((i) => selected.has(i.id)).map((i) => i.id);
    if (cartItemIds.length === 0) return;
    navigate("/checkout", { state: { cartItemIds } });
  }

  const total = items.filter((i) => selected.has(i.id)).reduce((sum, i) => sum + i.subtotal, 0);

  if (loading) return <p>불러오는 중...</p>;

  return (
    <div className="cart-page">
      <h1>장바구니</h1>
      {error && <p className="form-error">{error}</p>}
      {items.length === 0 && <p>장바구니가 비어 있습니다.</p>}
      <ul className="cart-list">
        {items.map((item) => (
          <li key={item.id} className="cart-item">
            <input type="checkbox" checked={selected.has(item.id)} onChange={() => toggle(item.id)} />
            <div className="cart-item-info">
              <div>{item.productName}</div>
              <div className="cart-item-meta">
                {item.size} / {item.color} · {item.unitPrice.toLocaleString()}원
              </div>
            </div>
            <input
              type="number"
              min={1}
              value={item.quantity}
              onChange={(e) => handleQuantityChange(item.id, Number(e.target.value))}
            />
            <div className="cart-item-subtotal">{item.subtotal.toLocaleString()}원</div>
            <button type="button" onClick={() => handleRemove(item.id)}>
              삭제
            </button>
          </li>
        ))}
      </ul>
      {items.length > 0 && (
        <div className="cart-summary">
          <span>합계: {total.toLocaleString()}원</span>
          <button type="button" onClick={handleCheckout} disabled={selected.size === 0}>
            선택 상품 주문하기
          </button>
        </div>
      )}
    </div>
  );
}
