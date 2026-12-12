import { useEffect, useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { api, money } from '../api.js'

export default function Orders() {
  const location = useLocation()
  const [orders, setOrders] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => { api.orders().then(setOrders).catch((e) => setError(e.message)) }, [])

  return (
    <>
      <h1>My orders</h1>
      {location.state?.placed && <p className="alert ok">Order #{location.state.placed} placed. Thank you! You can ask Sphere about it any time.</p>}
      {error && <p className="alert error">{error}</p>}
      {!orders && !error && <p className="muted">Loading…</p>}
      {orders?.length === 0 && (
        <div className="empty"><h2>No orders yet</h2><p>When you place an order it will appear here.</p><Link to="/" className="btn">Start shopping</Link></div>
      )}
      <div className="stack">
        {orders?.map((o) => (
          <article key={o.id} className="card order">
            <div className="row between">
              <strong>Order #{o.id}</strong>
              <span className={`status ${o.status.toLowerCase()}`}>{o.status}</span>
            </div>
            <p className="muted small">{new Date(o.createdAt).toLocaleString('en-IN', { dateStyle: 'medium', timeStyle: 'short' })} · {o.paymentMethod}</p>
            <ul>
              {o.items.map((i) => <li key={i.productId}>{i.name} × {i.quantity} <span className="muted">({money(i.unitPrice)} each)</span></li>)}
            </ul>
            <div className="row between">
              <span className="muted small">Ship to {o.shippingName}, {o.shippingAddress}</span>
              <strong>{money(o.total)}</strong>
            </div>
          </article>
        ))}
      </div>
    </>
  )
}
