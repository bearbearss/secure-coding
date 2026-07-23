import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { fetchCategories } from "../api/categories";
import { fetchProducts } from "../api/products";
import type { CategoryResponse, ProductSummaryResponse } from "../api/types";

export function ProductListPage() {
  const [categories, setCategories] = useState<CategoryResponse[]>([]);
  const [categoryId, setCategoryId] = useState<number | undefined>(undefined);
  const [keyword, setKeyword] = useState("");
  const [products, setProducts] = useState<ProductSummaryResponse[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    fetchCategories().then(setCategories).catch(() => setCategories([]));
  }, []);

  useEffect(() => {
    setLoading(true);
    fetchProducts({ categoryId, keyword: keyword || undefined, page: 0, size: 20 })
      .then((page) => setProducts(page.content))
      .finally(() => setLoading(false));
  }, [categoryId, keyword]);

  return (
    <div className="product-list-page">
      <h1>상품 목록</h1>
      <div className="product-filters">
        <select
          value={categoryId ?? ""}
          onChange={(e) => setCategoryId(e.target.value ? Number(e.target.value) : undefined)}
        >
          <option value="">전체 카테고리</option>
          {categories.map((c) => (
            <optgroup key={c.id} label={c.name}>
              <option value={c.id}>{c.name} (전체)</option>
              {c.children.map((child) => (
                <option key={child.id} value={child.id}>
                  {child.name}
                </option>
              ))}
            </optgroup>
          ))}
        </select>
        <input placeholder="상품명 검색" value={keyword} onChange={(e) => setKeyword(e.target.value)} />
      </div>

      {loading && <p>불러오는 중...</p>}
      {!loading && products.length === 0 && <p>표시할 상품이 없습니다.</p>}

      <div className="product-grid">
        {products.map((p) => (
          <Link to={`/products/${p.id}`} key={p.id} className="product-card">
            <div className="product-card-name">{p.name}</div>
            <div className="product-card-meta">{p.categoryName}</div>
            <div className="product-card-price">{p.basePrice.toLocaleString()}원</div>
          </Link>
        ))}
      </div>
    </div>
  );
}
