// JWT는 localStorage 대신 sessionStorage에 보관한다.
// localStorage는 브라우저를 닫아도 남아있어 XSS 발생 시 탈취된 토큰의 악용 기간이 길어진다.
// sessionStorage는 탭을 닫으면 사라지고, 토큰 자체도 만료시간이 짧게(기본 1시간) 설정되어 있어
// 노출 시간을 최소화한다. (완전한 대안은 httpOnly 쿠키지만 별도 서버측 세션/CSRF 처리가 필요하다.)
const STORAGE_KEY = "tiny_shop_access_token";

let inMemoryToken: string | null = sessionStorage.getItem(STORAGE_KEY);

export function getToken(): string | null {
  return inMemoryToken;
}

export function setToken(token: string): void {
  inMemoryToken = token;
  sessionStorage.setItem(STORAGE_KEY, token);
}

export function clearToken(): void {
  inMemoryToken = null;
  sessionStorage.removeItem(STORAGE_KEY);
}
