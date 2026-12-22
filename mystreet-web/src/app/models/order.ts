export type PaymentMethod = 'CASH_ON_DELIVERY' | 'MOCK_UPI';

export const PAYMENT_LABELS: Record<string, string> = {
  CASH_ON_DELIVERY: 'Pago contra entrega',
  MOCK_UPI: 'UPI simulado',
};

export const STATUS_LABELS: Record<string, string> = {
  PLACED: 'Registrado',
};

export interface OrderItemRequest {
  productId: string;
  size: string;
  quantity: number;
}

export interface CreateOrderRequest {
  paymentMethod: PaymentMethod;
  items: OrderItemRequest[];
}

export interface OrderItem {
  productId: string;
  productName: string;
  size: string;
  quantity: number;
  unitPrice: number;
  lineTotal: number;
}

export interface Order {
  id: string;
  status: string;
  paymentMethod: string;
  total: number;
  createdAt: string;
  items: OrderItem[];
}
