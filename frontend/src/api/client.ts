import type {
  CreateOrderRequest,
  CreatePizzaRequest,
  Order,
  OrderStatus,
  Pizza,
  UpdateOrderStatusRequest,
} from './types';

const BASE_URL =
  import.meta.env.VITE_API_BASE_URL ?? 'http://localhost:8080/api/v1';

export class ApiError extends Error {
  public readonly status: number;

  constructor(status: number, message: string) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
  }
}

async function request<T>(path: string, options?: RequestInit): Promise<T> {
  const response = await fetch(`${BASE_URL}${path}`, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...options?.headers,
    },
  });

  if (!response.ok) {
    let message = `Request failed with status ${response.status}`;
    try {
      const body = await response.json();
      message = body.detail || body.message || body.title || message;
    } catch {
      // Response body wasn't JSON; keep fallback message
    }
    throw new ApiError(response.status, message);
  }

  return response.json() as Promise<T>;
}

export const pizzaApi = {
  getPizzas: (available?: boolean) => {
    const query = available !== undefined ? `?available=${available}` : '';
    return request<Pizza[]>(`/pizzas${query}`);
  },
  addPizza: (payload: CreatePizzaRequest) =>
    request<Pizza>('/pizzas', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
};

export const orderApi = {
  createOrder: (payload: CreateOrderRequest) =>
    request<Order>('/orders', {
      method: 'POST',
      body: JSON.stringify(payload),
    }),
  getOrderByCode: (orderCode: string) =>
    request<Order>(`/orders/${orderCode}`),
  getOrders: (status?: OrderStatus) => {
    const query = status ? `?status=${status}` : '';
    return request<Order[]>(`/orders${query}`);
  },
  updateOrderStatus: (orderCode: string, status: OrderStatus) => {
    const payload: UpdateOrderStatusRequest = { status };
    return request<Order>(`/orders/${orderCode}/status`, {
      method: 'PATCH',
      body: JSON.stringify(payload),
    });
  },
};