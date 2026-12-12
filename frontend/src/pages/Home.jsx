import { useEffect, useMemo, useState } from 'react'
import { Link, useSearchParams } from 'react-router-dom'
import HeroCarousel from '../components/HeroCarousel.jsx'
import ProductCard from '../components/ProductCard.jsx'
import ProductRow from '../components/ProductRow.jsx'
import ProductImage from '../components/ProductImage.jsx'
import { api } from '../api.js'

const PERKS = [
  ['🚚', 'Free delivery', 'On orders above ₹999'],
  ['↩️', '10-day returns', 'Easy pickup from your door'],
  ['✅', '100% genuine', 'Brand-sourced, GST invoice'],
  ['🛡️', 'Warranty', '12 months on electronics'],
]

const ASK = [
  'Suggest a gift under ₹2000',
  'Which air purifier is good for a bedroom?',
  'What is your return policy?',
  'Is cash on delivery available?',
]
const ask = (detail) => window.dispatchEvent(new CustomEvent('ss:ask', { detail }))

function Results({ q, category, smart }) {
  const [products, setProducts] = useState([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [sort, setSort] = useState('relevance')

  useEffect(() => {
    let cancelled = false
    setLoading(true); setError('')
    const request = smart && q ? api.semanticSearch(q) : api.products({ category, q })
    request
      .then((list) => { if (!cancelled) setProducts(smart && q && category ? list.filter((p) => p.category === category) : list) })
      .catch((e) => { if (!cancelled) setError(e.message) })
      .finally(() => { if (!cancelled) setLoading(false) })
    return () => { cancelled = true }
  }, [q, category, smart])

  const sorted = useMemo(() => {
    const list = [...products]
    if (sort === 'low') list.sort((a, b) => a.price - b.price)
    if (sort === 'high') list.sort((a, b) => b.price - a.price)
    if (sort === 'rating') list.sort((a, b) => b.rating - a.rating)
    return list
  }, [products, sort])

  const title = q ? `Results for “${q}”${smart ? ' (AI smart search)' : ''}` : category

  return (
    <div className="wrap page">
      <p className="crumbs"><Link to="/">Home</Link> / {category || 'Search'}</p>
      <div className="results-head">
        <div>
          <h1>{title}</h1>
          {!loading && !error && <p className="muted">{sorted.length} product{sorted.length === 1 ? '' : 's'} found</p>}
        </div>
        <label className="sort">Sort by
          <select value={sort} onChange={(e) => setSort(e.target.value)}>
            <option value="relevance">Featured</option>
            <option value="rating">Customer rating</option>
            <option value="low">Price: low to high</option>
            <option value="high">Price: high to low</option>
          </select>
        </label>
      </div>
      {error && <p className="alert error">{error}</p>}
      {loading && !error && <p className="muted">Loading products…</p>}
      {!loading && !error && sorted.length === 0 && (
        <div className="empty">
          <h2>No products found</h2>
          <p>{smart ? 'Try describing it in different words, or switch off AI search.' : 'Try a different search or category.'}</p>
          <button className="btn" onClick={() => ask(q ? `Do you have ${q}?` : 'What products do you sell?')}>Ask Sphere</button>
        </div>
      )}
      <div className="grid">{sorted.map((p) => <ProductCard key={p.id} product={p} />)}</div>
    </div>
  )
}

function Landing() {
  const [products, setProducts] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => { api.products().then(setProducts).catch((e) => setError(e.message)) }, [])

  const categories = useMemo(() => [...new Set((products || []).map((p) => p.category))], [products])
  const byRating = useMemo(() => [...(products || [])].sort((a, b) => b.rating - a.rating), [products])

  return (
    <>
      <HeroCarousel />

      <section className="perks">
        <div className="wrap perks-grid">
          {PERKS.map(([icon, title, text]) => (
            <div key={title} className="perk"><span aria-hidden="true">{icon}</span><div><b>{title}</b><small>{text}</small></div></div>
          ))}
        </div>
      </section>

      {error && <div className="wrap"><p className="alert error">{error}</p></div>}
      {!products && !error && <div className="wrap"><p className="muted">Loading the store…</p></div>}

      {products && (
        <>
          <section className="wrap block">
            <h2>Shop by category</h2>
            <div className="cat-tiles">
              {categories.map((c) => {
                const rep = byRating.find((p) => p.category === c)
                return (
                  <Link key={c} to={`/?category=${encodeURIComponent(c)}`} className="cat-tile">
                    <ProductImage product={rep} />
                    <span>{c}</span>
                  </Link>
                )
              })}
            </div>
          </section>

          <ProductRow title="Top rated by customers" subtitle="Loved products with the best ratings" products={byRating.slice(0, 10)} />

          <section className="ai-band">
            <div className="wrap ai-inner">
              <div>
                <h2>Not sure what to buy? Ask Sphere.</h2>
                <p>Our AI assistant reads our policies and catalogue to find products, explain delivery and returns, and check your order status.</p>
              </div>
              <div className="ai-chips">
                {ASK.map((s) => <button key={s} className="chip-light" onClick={() => ask(s)}>{s}</button>)}
              </div>
            </div>
          </section>

          <ProductRow title="Budget picks under ₹1,500" subtitle="Great value, free delivery on bigger baskets" products={byRating.filter((p) => Number(p.price) <= 1500).slice(0, 10)} />

          {categories.map((c) => (
            <ProductRow key={c} title={c} products={byRating.filter((p) => p.category === c)} to={`/?category=${encodeURIComponent(c)}`} />
          ))}
        </>
      )}
    </>
  )
}

export default function Home() {
  const [params] = useSearchParams()
  const q = (params.get('q') || '').trim()
  const category = params.get('category') || ''
  const smart = params.get('smart') === '1'
  return q || category ? <Results q={q} category={category} smart={smart} /> : <Landing />
}
