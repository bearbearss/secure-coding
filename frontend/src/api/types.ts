export interface MemberResponse {
  email: string;
  name: string;
  phone: string;
  postcode: string | null;
  address: string | null;
  addressDetail: string | null;
  gradeName: string;
  discountRate: number;
  totalPurchaseAmount: number;
  role: "USER" | "ADMIN";
}

export interface LoginResponse {
  accessToken: string;
  tokenType: string;
  expiresInMs: number;
  member: MemberResponse;
}

export interface SignupPayload {
  email: string;
  password: string;
  name: string;
  phone: string;
  postcode: string;
  address: string;
  addressDetail: string;
}

export interface CategoryResponse {
  id: number;
  name: string;
  children: CategoryResponse[];
}

export interface ProductSummaryResponse {
  id: number;
  productCode: string;
  name: string;
  basePrice: number;
  manufacturer: string | null;
  categoryName: string;
}

export interface ProductOptionResponse {
  id: number;
  size: string;
  color: string;
  stockQuantity: number;
}

export interface ProductDetailResponse {
  id: number;
  productCode: string;
  name: string;
  basePrice: number;
  manufacturer: string | null;
  description: string | null;
  categoryName: string;
  options: ProductOptionResponse[];
  averageRating: number | null;
  reviewCount: number;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
}

export interface CartItemResponse {
  id: number;
  productOptionId: number;
  productId: number;
  productCode: string;
  productName: string;
  size: string;
  color: string;
  unitPrice: number;
  quantity: number;
  subtotal: number;
  addedAt: string;
}

export interface ShippingInfoInput {
  recipientName: string;
  recipientPhone: string;
  postcode: string;
  address: string;
  addressDetail: string;
}

export interface OrderItemResponse {
  id: number;
  productId: number;
  productCode: string;
  productName: string;
  size: string;
  color: string;
  quantity: number;
  priceAtOrder: number;
  subtotal: number;
  reviewed: boolean;
}

export interface PaymentResponse {
  paymentNumber: string;
  method: string;
  amount: number;
  paidAt: string;
}

export interface OrderResponse {
  id: number;
  status: string;
  totalAmount: number;
  orderDate: string;
  items: OrderItemResponse[];
  shippingInfo: ShippingInfoInput;
  payment: PaymentResponse | null;
}

export interface OrderSummaryResponse {
  id: number;
  status: string;
  totalAmount: number;
  orderDate: string;
  itemCount: number;
}

export interface ReviewResponse {
  id: number;
  reviewerName: string;
  rating: number;
  content: string | null;
  photoUrl: string | null;
  createdAt: string;
}

export interface ApiErrorBody {
  timestamp: string;
  status: number;
  code: string;
  message: string;
  errors: { field: string; reason: string }[];
}
