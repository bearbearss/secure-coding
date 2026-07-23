import { apiClient } from "./client";
import type { PageResponse, ReviewResponse } from "./types";

export function fetchProductReviews(productId: number, page = 0, size = 10) {
  return apiClient
    .get<PageResponse<ReviewResponse>>(`/api/products/${productId}/reviews`, { params: { page, size } })
    .then((res) => res.data);
}

export function createReview(orderItemId: number, rating: number, content: string, photo: File | null) {
  const form = new FormData();
  form.append("orderItemId", String(orderItemId));
  form.append("rating", String(rating));
  form.append("content", content);
  if (photo) {
    form.append("photo", photo);
  }
  return apiClient
    .post<ReviewResponse>("/api/reviews", form, { headers: { "Content-Type": "multipart/form-data" } })
    .then((res) => res.data);
}
