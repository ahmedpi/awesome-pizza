// Container/Smart component
// *Owns server state via TanStack query
// *Owns the client cart state via useState
// * Owns the order submission mutation via useMutation({ mutationFn: orderApi.createOrder })
// In onSuccess(order), call navigate(\/orders/${order.orderCode}`) usinguseNavigate() fromreact-router-dom`.

import { useMutation, useQuery } from "@tanstack/react-query"
import { orderApi, pizzaApi } from "../../api/client"
import { useState } from "react";
import { useNavigate } from "react-router-dom";


export function MenuPage() {
    const [cart, setCart] = useState<Record<string, number>>({});
    const [customerNote, setCustomerNote] = useState('');

    function addToCart(pizzaId: string) {
        setCart((prev) => ({
            ...prev,
            [pizzaId]: (prev[pizzaId] ?? 0) + 1,
        }));
    }

    function decrementFromCart(pizzaId: string) {
        setCart((prev) => {
            const current = prev[pizzaId] ?? 0;
            if (current <= 1) {
                const { [pizzaId]: _, ...rest } = prev;
                return rest;
            }
            return {
                ...prev,
                [pizzaId]: current - 1,
            };
        });
    }

    const {
        data: pizzas,
        isLoading,
        isError,
        error
    } = useQuery({
        queryKey: ['pizzas'],
        queryFn: () => pizzaApi.getPizzas(true),
    }
    );

    const cartItems = (pizzas ?? [])
        .filter((pizza) => (cart[pizza.id] ?? 0) > 0)
        .map((pizza) => {
            const quantity = cart[pizza.id];
            return {
                pizza,
                quantity,
                subtotal: pizza.price * quantity
            };
        });

    const totalAmount = cartItems.reduce((sum, item) => sum + item.subtotal, 0);


    const navigate = useNavigate();

    const createOrderMutation = useMutation({
        mutationFn: orderApi.createOrder,
        onSuccess: (createdOrder) => {
            navigate(`/orders/${createdOrder.orderCode}`);
        },
    });

    function handlePlaceOrder() {
        if (cartItems.length === 0) return;

        createOrderMutation.mutate({
            items: cartItems.map((item) => ({
                pizzaId: item.pizza.id,
                quantity: item.quantity,
            })),
            customerNote: customerNote.trim() || undefined,
        });
    }

    if (isLoading) {
        return <p>Loading menu...</p>
    }

    if (isError) {
        return <p style={{ color: 'salmon' }}>Failed to load menu: {error.message}</p>;
    }


    return (
        <div style={{ display: 'grid', gridTemplateColumns: '2fr 1fr', gap: '2rem', alignItems: 'start' }}>
            <div>
                <h2>Menu</h2>
                <div style={{ display: 'grid', gap: '1rem', marginTop: '1rem' }}>
                    {pizzas?.map((pizza) => {
                        const quantity = cart[pizza.id] ?? 0;

                        return (
                            <div
                                key={pizza.id}
                                style={{
                                    border: '1px solid #444',
                                    borderRadius: '8px',
                                    padding: '1rem',
                                    display: 'flex',
                                    justifyContent: 'space-between',
                                    alignItems: 'center',
                                }}
                            >
                                <div>
                                    <h3 style={{ margin: '0 0 0.25rem' }}>{pizza.name}</h3>
                                    {pizza.description && <p>{pizza.description}</p>}
                                </div>
                                <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
                                    <strong>€{pizza.price.toFixed(2)}</strong>
                                    <div style={{ display: 'flex', alignItems: 'center', gap: '0.35rem' }}>
                                        <button style={{ padding: '0.25rem 0.6rem', borderRadius: '6px', opacity: quantity === 0 ? 0.4 : 1 }}
                                            onClick={() => decrementFromCart(pizza.id)}
                                            disabled={quantity === 0}>
                                            -
                                        </button>
                                        <span style={{ minWidth: '1.5rem', textAlign: 'center' }}>{quantity}</span>
                                        <button style={{ padding: '0.25rem 0.6rem', borderRadius: '6px' }}
                                            onClick={() => addToCart(pizza.id)}>
                                            +
                                        </button>
                                    </div>
                                </div>
                            </div>
                        )
                    })}
                </div>
            </div>
            <div style={{ border: '1px solid #444', borderRadius: '8px', padding: '1.25rem' }}>
                <h3 style={{ marginTop: 0 }}>Your Order</h3>
                {cartItems.length === 0 ? (
                    <p style={{ opacity: 0.7 }}>
                        Your cart is empty. Add a pizza to get started.
                    </p>
                ) : (
                    <div>
                        {cartItems.map((item) => (
                            <div key={item.pizza.id} style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '0.5rem' }}>
                                <span>
                                    {item.pizza.name} x {item.quantity}
                                </span>
                                <span>
                                    €{item.subtotal.toFixed(2)}
                                </span>
                            </div>
                        ))
                        }
                        <div style={{ display: 'flex', justifyContent: 'space-between', borderTop: '1px solid #444', paddingTop: '0.75rem', marginTop: '0.75rem' }}>
                            <strong>Total</strong>
                            <strong>€{totalAmount.toFixed(2)}</strong>
                        </div>
                        <div style={{ marginTop: '1rem', display: 'flex', flexDirection: 'column', gap: '0.4rem' }}>
                            <label>
                                Note for the kitchen (optional)
                            </label>
                            <textarea
                                value={customerNote}
                                onChange={(e) => setCustomerNote(e.target.value)}
                                placeholder="Well done, extra basil, allergies..."
                                style={{ width: '100%', boxSizing: 'border-box', padding: '0.5rem', borderRadius: '6px' }}>

                            </textarea>
                        </div>
                        {createOrderMutation.isError && (
                            <p style={{ color: 'salmon' }}>
                                {createOrderMutation.error.message}
                            </p>
                        )}
                        <button onClick={() => handlePlaceOrder()}
                            disabled={createOrderMutation.isPending}
                            style={{ width: '100%', marginTop: '1rem', padding: '0.75rem', fontWeight: 'bold' }}>

                            {createOrderMutation.isPending ? 'Placing order...' : 'Place Order'}

                        </button>
                    </div>
                )}
            </div>
        </div>
    );
}