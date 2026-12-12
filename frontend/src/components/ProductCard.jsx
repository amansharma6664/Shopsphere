import { useState } from 'react'
import { Link } from 'react-router-dom'
import ProductImage from './ProductImage.jsx'
import { money, FREE_SHIPPING_THRESHOLD } from '../api.js'
import { useCart } from '../context/CartContext.jsx'

export function Stars({ value, count }) {
  const v = Number(value)
  return (
    <span className="stars" aria-label={`Rated ${v} out of 5`}>
      <span className="stars-bar" style={{ '--pct': `${(v / 5) * 100}%` }} aria-hidden="true">★★★★★</span>
      <b>{v.toFixed(1)}</b>{count ? <em> ({count})</em> : null}
    </span>
  )
}

export default function ProductCard({ product }) {
  const { add } = useCart()
  const [added, setAdded] = useState(false)
  const out = product.stock <= 0
  const badge = out ? 'Sold out' : product.rating >= 4.6 ? 'Top rated' : product.stock <= 5 ? `Only ${product.stock} left` : null

  function quickAdd() {
    add(product)
    setAdded(true)
    setTimeout(() => setAdded(false), 1400)
  }

  return (
    <article className="pcard">
      <Link to={`/product/${product.id}`} className="pcard-img" aria-label={product.name}>
        <ProductImage product={product} />
        {badge && <span className={`tag ${out ? 'tag-out' : product.stock <= 5 ? 'tag-low' : ''}`}>{badge}</span>}
      </Link>
      <div className="pcard-body">
        <p className="brand-line">{product.brand}</p>
        <h3><Link to={`/product/${product.id}`}>{product.name}</Link></h3>
        <Stars value={product.rating} />
        <div className="price-line">
          <strong>{money(product.price)}</strong>
          {Number(product.price) >= FREE_SHIPPING_THRESHOLD && <span className="free">Free delivery</span>}
        </div>
        <button className={`btn full ${added ? 'done' : ''}`} disabled={out} onClick={quickAdd}>
          {out ? 'Out of stock' : added ? 'Added to cart ✓' : 'Add to cart'}
        </button>
      </div>
    </article>
  )
}
