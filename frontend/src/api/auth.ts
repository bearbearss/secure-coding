import { apiClient } from "./client";
import type { LoginResponse, MemberResponse, SignupPayload } from "./types";

export function signup(payload: SignupPayload) {
  return apiClient.post<MemberResponse>("/api/auth/signup", payload).then((res) => res.data);
}

export function login(email: string, password: string) {
  return apiClient.post<LoginResponse>("/api/auth/login", { email, password }).then((res) => res.data);
}

export function fetchMe() {
  return apiClient.get<MemberResponse>("/api/members/me").then((res) => res.data);
}

export interface MemberUpdatePayload {
  name: string;
  phone: string;
  postcode: string;
  address: string;
  addressDetail: string;
}

export function updateProfile(payload: MemberUpdatePayload) {
  return apiClient.put<MemberResponse>("/api/members/me", payload).then((res) => res.data);
}

export function changePassword(currentPassword: string, newPassword: string) {
  return apiClient.patch<void>("/api/members/me/password", { currentPassword, newPassword });
}
