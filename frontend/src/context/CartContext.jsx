import { createContext, useContext, useEffect, useMemo, useState } from 'react'

const CartCtx = createContext(null)
export const useCart = () => useContext(CartCtx)

const MAX_QTY = 10

export function CartProvider({ children }) {
  const [items, setItems] = useState(() => {
    try { return JSON.parse(localStorage.getItem('ss_cart') || '[]') } catch { return [] }
  })

  useEffect(() => { localStorage.setItem('ss_cart', JSON.stringify(items)) }, [items])

  const api = useMemo(() => ({
    items,
    add(product, qty = 1) {
      setItems((cur) => {
        const found = cur.find((i) => i.product.id === product.id)
        const limit = Math.min(MAX_QTY, product.stock)
        if (found) {
          return cur.map((i) => i.product.id === product.id
            ? { ...i, product, quantity: Math.min(limit, i.quantity + qty) } : i)
        }
        return [...cur, { product, quantity: Math.min(limit, qty) }]
      })
    },
    setQty(id, qty) {
      setItems((cur) => cur
        .map((i) => i.product.id === id ? { ...i, quantity: Math.max(1, Math.min(MAX_QTY, i.product.stock, qty)) } : i))
    },
    remove(id) { setItems((cur) => cur.filter((i) => i.product.id !== id)) },
    clear() { setItems([]) },
    count: items.reduce((n, i) => n + i.quantity, 0),
    subtotal: items.reduce((sum, i) => sum + Number(i.product.price) * i.quantity, 0),
  }), [items])

  return <CartCtx.Provider value={api}>{children}</CartCtx.Provider>
}
