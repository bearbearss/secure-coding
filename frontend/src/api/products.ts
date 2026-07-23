import { apiClient } from "./client";
import type { PageResponse, ProductDetailResponse, ProductSummaryResponse } from "./types";

export interface ProductListParams {
  categoryId?: number;
  keyword?: string;
  page?: number;
  size?: number;
}

export function fetchProducts(params: ProductListParams) {
  return apiClient
    .get<PageResponse<ProductSummaryResponse>>("/api/products", { params })
    .then((res) => res.data);
}

export function fetchProductDetail(id: number) {
  return apiClient.get<ProductDetailResponse>(`/api/products/${id}`).then((res) => res.data);
}

export interface ProductOptionInput {
  size: string;
  color: string;
  stockQuantity: number;
}

export interface ProductCreateInput {
  productCode: string;
  name: string;
  basePrice: number;
  manufacturer: string;
  description: string;
  categoryId: number;
  options: ProductOptionInput[];
}

export function createProduct(payload: ProductCreateInput) {
  return apiClient.post<ProductDetailResponse>("/api/admin/products", payload).then((res) => res.data);
}

export function updateStock(optionId: number, stockQuantity: number) {
  return apiClient
    .patch(`/api/admin/products/options/${optionId}/stock`, { stockQuantity })
    .then((res) => res.data);
}
