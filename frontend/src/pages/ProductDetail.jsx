import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import ProductImage from '../components/ProductImage.jsx'
import ProductCard, { Stars } from '../components/ProductCard.jsx'
import { api, money, FREE_SHIPPING_THRESHOLD, SHIPPING_FEE } from '../api.js'
import { useCart } from '../context/CartContext.jsx'

export default function ProductDetail() {
  const { id } = useParams()
  const { add } = useCart()
  const [product, setProduct] = useState(null)
  const [similar, setSimilar] = useState([])
  const [qty, setQty] = useState(1)
  const [added, setAdded] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    setProduct(null); setError(''); setQty(1); setAdded(false); setSimilar([])
    window.scrollTo({ top: 0 })
    api.product(id)
      .then((p) => {
        setProduct(p)
        // AI-powered "you may also like": semantic neighbours of this product
        api.semanticSearch(p.name).then((list) => setSimilar(list.filter((x) => x.id !== p.id).slice(0, 5))).catch(() => {})
      })
      .catch((e) => setError(e.message))
  }, [id])

  if (error) return <div className="empty"><h2>Product not found</h2><p>{error}</p><Link to="/" className="btn">Back to shop</Link></div>
  if (!product) return <p className="muted">Loading…</p>

  const out = product.stock <= 0
  const max = Math.max(1, Math.min(10, product.stock))
  const free = Number(product.price) >= FREE_SHIPPING_THRESHOLD
  const ask = (detail) => window.dispatchEvent(new CustomEvent('ss:ask', { detail }))

  return (
    <>
      <p className="crumbs"><Link to="/">Home</Link> / <Link to={`/?category=${encodeURIComponent(product.category)}`}>{product.category}</Link> / {product.name}</p>
      <div className="detail">
        <div className="detail-media"><ProductImage product={product} size="hero" /></div>

        <div className="detail-info">
          <p className="brand-line">{product.brand}</p>
          <h1>{product.name}</h1>
          <div className="row"><Stars value={product.rating} />
            <span className={`stock ${out ? 'out' : product.stock <= 5 ? 'low' : ''}`}>{out ? 'Out of stock' : product.stock <= 5 ? `Only ${product.stock} left` : 'In stock'}</span></div>
          <hr />
          <p className="price big">{money(product.price)} <span className="muted small">inclusive of all taxes</span></p>
          <p className="desc">{product.description}</p>

          <div className="row gap">
            <div className="qty" role="group" aria-label="Quantity">
              <button onClick={() => setQty((q) => Math.max(1, q - 1))} aria-label="Decrease quantity">−</button>
              <output>{qty}</output>
              <button onClick={() => setQty((q) => Math.min(max, q + 1))} aria-label="Increase quantity">+</button>
            </div>
            <button className="btn big" disabled={out} onClick={() => { add(product, qty); setAdded(true) }}>Add to cart</button>
            <button className="btn ghost big" onClick={() => ask(`Tell me about the ${product.name}: warranty, care and delivery.`)}>Ask Sphere about this</button>
          </div>
          {added && <p className="alert ok">Added to your cart. <Link to="/cart">Go to cart</Link></p>}

          <ul className="assure">
            <li><b>{free ? 'Free delivery' : `Delivery ${money(SHIPPING_FEE)}`}</b><span>{free ? 'This item qualifies for free standard delivery' : `Free above ${money(FREE_SHIPPING_THRESHOLD)} cart value`}</span></li>
            <li><b>10-day returns</b><span>Easy pickup (7 days for electronics)</span></li>
            <li><b>Genuine product</b><span>Brand warranty and GST invoice</span></li>
            <li><b>Cash on Delivery</b><span>Available on orders up to ₹20,000</span></li>
          </ul>
        </div>
      </div>

      {similar.length > 0 && (
        <section className="block">
          <h2>You may also like</h2>
          <div className="grid">{similar.map((p) => <ProductCard key={p.id} product={p} />)}</div>
        </section>
      )}
    </>
  )
}
