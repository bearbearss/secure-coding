import { useEffect, useState, type FormEvent } from "react";
import { fetchCategories, createCategory } from "../api/categories";
import { createProduct, fetchProductDetail, fetchProducts, updateStock } from "../api/products";
import { extractErrorMessage } from "../api/client";
import type { CategoryResponse, ProductDetailResponse, ProductSummaryResponse } from "../api/types";

const SIZE_OPTIONS = ["S", "M", "L"];
const COLOR_OPTIONS = ["BLACK", "WHITE", "GRAY", "NAVY", "BEIGE"];

export function AdminProductsPage() {
  const [categories, setCategories] = useState<CategoryResponse[]>([]);
  const [products, setProducts] = useState<ProductSummaryResponse[]>([]);
  const [message, setMessage] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  function loadCategories() {
    fetchCategories().then(setCategories);
  }
  function loadProducts() {
    fetchProducts({ page: 0, size: 50 }).then((page) => setProducts(page.content));
  }

  useEffect(() => {
    loadCategories();
    loadProducts();
  }, []);

  return (
    <div className="admin-products-page">
      <h1>상품 관리 (관리자)</h1>
      {message && <p className="form-info">{message}</p>}
      {error && <p className="form-error">{error}</p>}

      <CategoryForm
        categories={categories}
        onCreated={() => {
          setMessage("카테고리가 생성되었습니다.");
          loadCategories();
        }}
        onError={setError}
      />

      <ProductForm
        categories={categories}
        onCreated={() => {
          setMessage("상품이 등록되었습니다.");
          loadProducts();
        }}
        onError={setError}
      />

      <section>
        <h2>등록된 상품 / 재고 수정</h2>
        <ul className="admin-product-list">
          {products.map((p) => (
            <AdminProductRow key={p.id} summary={p} onError={setError} onUpdated={loadProducts} />
          ))}
        </ul>
      </section>
    </div>
  );
}

function CategoryForm({
  categories,
  onCreated,
  onError,
}: {
  categories: CategoryResponse[];
  onCreated: () => void;
  onError: (msg: string) => void;
}) {
  const [name, setName] = useState("");
  const [parentId, setParentId] = useState<string>("");

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    try {
      await createCategory(name, parentId ? Number(parentId) : null);
      setName("");
      setParentId("");
      onCreated();
    } catch (err) {
      onError(extractErrorMessage(err, "카테고리 생성에 실패했습니다."));
    }
  }

  return (
    <section>
      <h2>카테고리 추가</h2>
      <form onSubmit={handleSubmit} className="inline-form">
        <input placeholder="카테고리명" required value={name} onChange={(e) => setName(e.target.value)} />
        <select value={parentId} onChange={(e) => setParentId(e.target.value)}>
          <option value="">최상위 카테고리</option>
          {categories.map((c) => (
            <option key={c.id} value={c.id}>
              {c.name}
            </option>
          ))}
        </select>
        <button type="submit">추가</button>
      </form>
    </section>
  );
}

function ProductForm({
  categories,
  onCreated,
  onError,
}: {
  categories: CategoryResponse[];
  onCreated: () => void;
  onError: (msg: string) => void;
}) {
  const [form, setForm] = useState({
    productCode: "",
    name: "",
    basePrice: "",
    manufacturer: "",
    description: "",
    categoryId: "",
  });
  const [options, setOptions] = useState([{ size: "M", color: "BLACK", stockQuantity: 10 }]);

  function updateOption(index: number, field: "size" | "color" | "stockQuantity", value: string) {
    setOptions((prev) =>
      prev.map((o, i) => (i === index ? { ...o, [field]: field === "stockQuantity" ? Number(value) : value } : o)),
    );
  }

  async function handleSubmit(e: FormEvent) {
    e.preventDefault();
    try {
      await createProduct({
        productCode: form.productCode,
        name: form.name,
        basePrice: Number(form.basePrice),
        manufacturer: form.manufacturer,
        description: form.description,
        categoryId: Number(form.categoryId),
        options,
      });
      setForm({ productCode: "", name: "", basePrice: "", manufacturer: "", description: "", categoryId: "" });
      setOptions([{ size: "M", color: "BLACK", stockQuantity: 10 }]);
      onCreated();
    } catch (err) {
      onError(extractErrorMessage(err, "상품 등록에 실패했습니다."));
    }
  }

  const flatCategories = categories.flatMap((c) => [c, ...c.children]);

  return (
    <section>
      <h2>상품 등록</h2>
      <form onSubmit={handleSubmit} className="stacked-form">
        <label>
          상품코드
          <input required value={form.productCode} onChange={(e) => setForm((p) => ({ ...p, productCode: e.target.value }))} />
        </label>
        <label>
          상품명
          <input required value={form.name} onChange={(e) => setForm((p) => ({ ...p, name: e.target.value }))} />
        </label>
        <label>
          기본가격
          <input
            type="number"
            required
            value={form.basePrice}
            onChange={(e) => setForm((p) => ({ ...p, basePrice: e.target.value }))}
          />
        </label>
        <label>
          제조사
          <input value={form.manufacturer} onChange={(e) => setForm((p) => ({ ...p, manufacturer: e.target.value }))} />
        </label>
        <label>
          설명
          <textarea value={form.description} onChange={(e) => setForm((p) => ({ ...p, description: e.target.value }))} />
        </label>
        <label>
          카테고리
          <select required value={form.categoryId} onChange={(e) => setForm((p) => ({ ...p, categoryId: e.target.value }))}>
            <option value="">선택</option>
            {flatCategories.map((c) => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>
        </label>

        <fieldset>
          <legend>옵션 (사이즈/색상/재고)</legend>
          {options.map((o, i) => (
            <div key={i} className="inline-form">
              <select value={o.size} onChange={(e) => updateOption(i, "size", e.target.value)}>
                {SIZE_OPTIONS.map((s) => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ))}
              </select>
              <select value={o.color} onChange={(e) => updateOption(i, "color", e.target.value)}>
                {COLOR_OPTIONS.map((c) => (
                  <option key={c} value={c}>
                    {c}
                  </option>
                ))}
              </select>
              <input
                type="number"
                min={0}
                value={o.stockQuantity}
                onChange={(e) => updateOption(i, "stockQuantity", e.target.value)}
              />
            </div>
          ))}
          <button type="button" onClick={() => setOptions((prev) => [...prev, { size: "M", color: "BLACK", stockQuantity: 0 }])}>
            옵션 추가
          </button>
        </fieldset>

        <button type="submit">상품 등록</button>
      </form>
    </section>
  );
}

function AdminProductRow({
  summary,
  onError,
  onUpdated,
}: {
  summary: ProductSummaryResponse;
  onError: (msg: string) => void;
  onUpdated: () => void;
}) {
  const [detail, setDetail] = useState<ProductDetailResponse | null>(null);
  const [expanded, setExpanded] = useState(false);

  function load() {
    fetchProductDetail(summary.id).then(setDetail);
  }

  async function handleStockChange(optionId: number, value: string) {
    try {
      await updateStock(optionId, Number(value));
      load();
      onUpdated();
    } catch (err) {
      onError(extractErrorMessage(err, "재고 수정에 실패했습니다."));
    }
  }

  return (
    <li className="admin-product-row">
      <button
        type="button"
        onClick={() => {
          setExpanded((v) => !v);
          if (!detail) load();
        }}
      >
        {summary.name} ({summary.productCode}) - {summary.basePrice.toLocaleString()}원
      </button>
      {expanded && detail && (
        <ul className="admin-option-list">
          {detail.options.map((o) => (
            <li key={o.id}>
              {o.size} / {o.color} · 재고{" "}
              <input
                type="number"
                min={0}
                defaultValue={o.stockQuantity}
                onBlur={(e) => handleStockChange(o.id, e.target.value)}
              />
            </li>
          ))}
        </ul>
      )}
    </li>
  );
}
