import { apiClient } from "./client";
import type { CategoryResponse } from "./types";

export function fetchCategories() {
  return apiClient.get<CategoryResponse[]>("/api/categories").then((res) => res.data);
}

export function createCategory(name: string, parentId: number | null) {
  return apiClient.post<CategoryResponse>("/api/admin/categories", { name, parentId }).then((res) => res.data);
}
