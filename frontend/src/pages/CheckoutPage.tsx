import { useState, type FormEvent } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import { createOrder } from "../api/orders";
import { extractErrorMessage } from "../api/client";
import { useAuth } from "../context/AuthContext";

export function CheckoutPage() {
  const location = useLocation() as { state?: { cartItemIds: number[] } };
  const navigate = useNavigate();
  const { member, refresh } = useAuth();
  const cartItemIds = location.state?.cartItemIds ?? [];

  const [form, setForm] = useState({
    recipientName: member?.name ?? "",
    recipientPhone: member?.phone ?? "",
    postcode: member?.postcode ?? "",
    address: member?.address ?? "",
    addressDetail: member?.addressDetail ?? "",
  });
  const [paymentMethod, setPaymentMethod] = useState("CREDIT_CARD");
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
      const order = await createOrder({ cartItemIds, shippingInfo: form, paymentMethod });
      // 결제 완료 시 누적구매액/등급이 서버에서 갱신되므로 클라이언트 상태도 다시 불러온다.
      await refresh();
      navigate(`/orders/${order.id}`, { replace: true });
    } catch (err) {
      setError(extractErrorMessage(err, "주문에 실패했습니다."));
    } finally {
      setSubmitting(false);
    }
  }

  if (cartItemIds.length === 0) {
    return <p>주문할 상품이 선택되지 않았습니다. 장바구니에서 다시 시도해 주세요.</p>;
  }

  return (
    <div className="form-page">
      <h1>주문/결제</h1>
      <form onSubmit={handleSubmit} className="stacked-form">
        <label>
          수취인 이름
          <input required value={form.recipientName} onChange={update("recipientName")} />
        </label>
        <label>
          연락처
          <input required value={form.recipientPhone} onChange={update("recipientPhone")} />
        </label>
        <label>
          우편번호
          <input required value={form.postcode} onChange={update("postcode")} />
        </label>
        <label>
          주소
          <input required value={form.address} onChange={update("address")} />
        </label>
        <label>
          상세주소
          <input value={form.addressDetail} onChange={update("addressDetail")} />
        </label>
        <label>
          결제수단
          <select value={paymentMethod} onChange={(e) => setPaymentMethod(e.target.value)}>
            <option value="CREDIT_CARD">신용카드</option>
            <option value="SIMPLE_PAY">간편결제</option>
            <option value="BANK_TRANSFER">계좌이체</option>
          </select>
        </label>
        {error && <p className="form-error">{error}</p>}
        <button type="submit" disabled={submitting}>
          {submitting ? "결제 처리 중..." : "결제하기"}
        </button>
      </form>
    </div>
  );
}
