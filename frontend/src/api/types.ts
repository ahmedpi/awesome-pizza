import type {components} from './schema';

type Schemas = components['schemas'];

// Domain Models (Responses)
export type Pizza = Schemas['PizzaResponse'];
export type Order = Schemas['OrderResponse'];
export type OrderItem = Schemas['OrderItemResponse'];
export type OrderStatus = NonNullable<Order['status']>;

// Payloads (Requests)
export type CreatePizzaRequest = Schemas['PizzaRequest'];
export type CreateOrderRequest = Schemas['OrderRequest'];
export type OrderItemInput = Schemas['OrderItemRequest'];
export type UpdateOrderStatusRequest = Schemas['UpdateOrderStatusRequest'];