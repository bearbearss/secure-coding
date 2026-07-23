import { useState, type FormEvent } from "react";
import { changePassword, updateProfile } from "../api/auth";
import { extractErrorMessage } from "../api/client";
import { useAuth } from "../context/AuthContext";

export function MyPage() {
  const { member, refresh } = useAuth();
  const [form, setForm] = useState({
    name: member?.name ?? "",
    phone: member?.phone ?? "",
    postcode: member?.postcode ?? "",
    address: member?.address ?? "",
    addressDetail: member?.addressDetail ?? "",
  });
  const [profileMessage, setProfileMessage] = useState<string | null>(null);
  const [profileError, setProfileError] = useState<string | null>(null);

  const [pwForm, setPwForm] = useState({ currentPassword: "", newPassword: "" });
  const [pwMessage, setPwMessage] = useState<string | null>(null);
  const [pwError, setPwError] = useState<string | null>(null);

  if (!member) return null;

  function updateField(field: keyof typeof form) {
    return (e: React.ChangeEvent<HTMLInputElement>) => setForm((prev) => ({ ...prev, [field]: e.target.value }));
  }

  async function handleProfileSubmit(e: FormEvent) {
    e.preventDefault();
    setProfileError(null);
    setProfileMessage(null);
    try {
      await updateProfile(form);
      await refresh();
      setProfileMessage("정보가 수정되었습니다.");
    } catch (err) {
      setProfileError(extractErrorMessage(err, "정보 수정에 실패했습니다."));
    }
  }

  async function handlePasswordSubmit(e: FormEvent) {
    e.preventDefault();
    setPwError(null);
    setPwMessage(null);
    try {
      await changePassword(pwForm.currentPassword, pwForm.newPassword);
      setPwMessage("비밀번호가 변경되었습니다.");
      setPwForm({ currentPassword: "", newPassword: "" });
    } catch (err) {
      setPwError(extractErrorMessage(err, "비밀번호 변경에 실패했습니다."));
    }
  }

  return (
    <div className="my-page">
      <h1>마이페이지</h1>
      <p>
        이메일: {member.email} · 등급: {member.gradeName} (할인율 {member.discountRate}%) · 누적구매액{" "}
        {member.totalPurchaseAmount.toLocaleString()}원
      </p>

      <h2>내 정보 수정</h2>
      <form onSubmit={handleProfileSubmit} className="stacked-form">
        <label>
          이름
          <input required value={form.name} onChange={updateField("name")} />
        </label>
        <label>
          휴대전화
          <input required value={form.phone} onChange={updateField("phone")} />
        </label>
        <label>
          우편번호
          <input value={form.postcode} onChange={updateField("postcode")} />
        </label>
        <label>
          주소
          <input value={form.address} onChange={updateField("address")} />
        </label>
        <label>
          상세주소
          <input value={form.addressDetail} onChange={updateField("addressDetail")} />
        </label>
        {profileMessage && <p className="form-info">{profileMessage}</p>}
        {profileError && <p className="form-error">{profileError}</p>}
        <button type="submit">저장</button>
      </form>

      <h2>비밀번호 변경</h2>
      <form onSubmit={handlePasswordSubmit} className="stacked-form">
        <label>
          현재 비밀번호
          <input
            type="password"
            required
            value={pwForm.currentPassword}
            onChange={(e) => setPwForm((prev) => ({ ...prev, currentPassword: e.target.value }))}
          />
        </label>
        <label>
          새 비밀번호 (영문+숫자 8자 이상)
          <input
            type="password"
            required
            value={pwForm.newPassword}
            onChange={(e) => setPwForm((prev) => ({ ...prev, newPassword: e.target.value }))}
          />
        </label>
        {pwMessage && <p className="form-info">{pwMessage}</p>}
        {pwError && <p className="form-error">{pwError}</p>}
        <button type="submit">비밀번호 변경</button>
      </form>
    </div>
  );
}
