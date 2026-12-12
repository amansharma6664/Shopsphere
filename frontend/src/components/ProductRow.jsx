import { useRef } from 'react'
import { Link } from 'react-router-dom'
import ProductCard from './ProductCard.jsx'

// A horizontally scrolling shelf of products, like the rows on big shopping sites.
export default function ProductRow({ title, subtitle, products, to }) {
  const ref = useRef(null)
  if (!products.length) return null
  const scroll = (dir) => ref.current?.scrollBy({ left: dir * ref.current.clientWidth * 0.85, behavior: 'smooth' })
  return (
    <section className="wrap shelf">
      <div className="shelf-head">
        <div>
          <h2>{title}</h2>
          {subtitle && <p className="muted">{subtitle}</p>}
        </div>
        <div className="shelf-actions">
          {to && <Link to={to} className="see-all">See all</Link>}
          <button className="round" onClick={() => scroll(-1)} aria-label="Scroll left">‹</button>
          <button className="round" onClick={() => scroll(1)} aria-label="Scroll right">›</button>
        </div>
      </div>
      <div className="shelf-track" ref={ref}>
        {products.map((p) => <div className="shelf-item" key={p.id}><ProductCard product={p} /></div>)}
      </div>
    </section>
  )
}
