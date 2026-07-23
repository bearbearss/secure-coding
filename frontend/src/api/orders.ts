import { apiClient } from "./client";
import type { OrderResponse, OrderSummaryResponse, PageResponse, ShippingInfoInput } from "./types";

export interface OrderCreatePayload {
  cartItemIds: number[];
  shippingInfo: ShippingInfoInput;
  paymentMethod: string;
}

export function createOrder(payload: OrderCreatePayload) {
  return apiClient.post<OrderResponse>("/api/orders", payload).then((res) => res.data);
}

export function fetchMyOrders(page = 0, size = 10) {
  return apiClient
    .get<PageResponse<OrderSummaryResponse>>("/api/orders", { params: { page, size, sort: "orderDate,desc" } })
    .then((res) => res.data);
}

export function fetchOrderDetail(orderId: number) {
  return apiClient.get<OrderResponse>(`/api/orders/${orderId}`).then((res) => res.data);
}
