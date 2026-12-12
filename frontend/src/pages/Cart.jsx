import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import ProductImage from '../components/ProductImage.jsx'
import { api, money, FREE_SHIPPING_THRESHOLD, SHIPPING_FEE } from '../api.js'
import { useCart } from '../context/CartContext.jsx'
import { useAuth } from '../context/AuthContext.jsx'

export default function Cart() {
  const { items, setQty, remove, clear, subtotal } = useCart()
  const { user } = useAuth()
  const navigate = useNavigate()
  const [form, setForm] = useState({ shippingName: user?.name || '', shippingAddress: '', phone: '', paymentMethod: 'COD' })
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  const shipping = subtotal === 0 || subtotal >= FREE_SHIPPING_THRESHOLD ? 0 : SHIPPING_FEE
  const total = subtotal + shipping
  const set = (k) => (e) => setForm((f) => ({ ...f, [k]: e.target.value }))

  async function placeOrder(e) {
    e.preventDefault()
    setBusy(true); setError('')
    try {
      const order = await api.placeOrder({
        items: items.map((i) => ({ productId: i.product.id, quantity: i.quantity })),
        ...form,
      })
      clear()
      navigate('/orders', { state: { placed: order.id } })
    } catch (err) {
      setError(err.message)
    } finally {
      setBusy(false)
    }
  }

  if (items.length === 0) {
    return (
      <div className="empty">
        <h2>Your cart is empty</h2>
        <p>Add something you like and it will show up here.</p>
        <Link to="/" className="btn">Continue shopping</Link>
      </div>
    )
  }

  return (
    <>
      <h1>Your cart</h1>
      <div className="cart">
        <div className="cart-items">
          {items.map(({ product, quantity }) => (
            <div key={product.id} className="cart-row">
              <ProductImage product={product} size="thumb" />
              <div className="grow">
                <Link to={`/product/${product.id}`}><strong>{product.name}</strong></Link>
                <p className="muted small">{money(product.price)} each</p>
                <button className="link" onClick={() => remove(product.id)}>Remove</button>
              </div>
              <label className="qty">
                <span className="sr">Quantity</span>
                <button onClick={() => setQty(product.id, quantity - 1)} aria-label="Decrease quantity">−</button>
                <output>{quantity}</output>
                <button onClick={() => setQty(product.id, quantity + 1)} aria-label="Increase quantity">+</button>
              </label>
              <strong className="line-total">{money(Number(product.price) * quantity)}</strong>
            </div>
          ))}
        </div>

        <aside className="summary">
          <h2>Order summary</h2>
          <div className="row between"><span>Subtotal</span><span>{money(subtotal)}</span></div>
          <div className="row between"><span>Shipping</span><span>{shipping === 0 ? 'Free' : money(shipping)}</span></div>
          {shipping > 0 && <p className="muted small">Add {money(FREE_SHIPPING_THRESHOLD - subtotal)} more for free delivery.</p>}
          <div className="row between total"><strong>Total</strong><strong>{money(total)}</strong></div>

          {!user ? (
            <div className="alert">
              <p>Log in to place your order.</p>
              <Link to="/login" state={{ from: '/cart' }} className="btn full">Log in</Link>
              <p className="small"><Link to="/register" state={{ from: '/cart' }}>Create an account</Link></p>
            </div>
          ) : (
            <form onSubmit={placeOrder} className="stack">
              <label>Full name<input required value={form.shippingName} onChange={set('shippingName')} maxLength={100} /></label>
              <label>Phone<input required value={form.phone} onChange={set('phone')} placeholder="+91 98765 43210" inputMode="tel" /></label>
              <label>Delivery address<textarea required rows={3} value={form.shippingAddress} onChange={set('shippingAddress')} maxLength={500} /></label>
              <label>Payment method
                <select value={form.paymentMethod} onChange={set('paymentMethod')}>
                  <option value="COD">Cash on Delivery</option>
                  <option value="UPI">UPI (demo - no real charge)</option>
                  <option value="CARD">Card (demo - no real charge)</option>
                </select>
              </label>
              {error && <p className="alert error">{error}</p>}
              <button className="btn accent full" disabled={busy}>{busy ? 'Placing order…' : `Place order · ${money(total)}`}</button>
            </form>
          )}
        </aside>
      </div>
    </>
  )
}
