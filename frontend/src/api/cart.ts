import { apiClient } from "./client";
import type { CartItemResponse } from "./types";

export function fetchCart() {
  return apiClient.get<CartItemResponse[]>("/api/cart").then((res) => res.data);
}

export function addToCart(productOptionId: number, quantity: number) {
  return apiClient.post<CartItemResponse>("/api/cart", { productOptionId, quantity }).then((res) => res.data);
}

export function updateCartQuantity(cartItemId: number, quantity: number) {
  return apiClient.put<CartItemResponse>(`/api/cart/${cartItemId}`, { quantity }).then((res) => res.data);
}

export function removeCartItem(cartItemId: number) {
  return apiClient.delete(`/api/cart/${cartItemId}`);
}
