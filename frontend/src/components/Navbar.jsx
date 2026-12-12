import { useEffect, useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { api } from '../api.js'
import { useAuth } from '../context/AuthContext.jsx'
import { useCart } from '../context/CartContext.jsx'

export default function Navbar() {
  const { user, logout } = useAuth()
  const { count } = useCart()
  const navigate = useNavigate()
  const [params] = useSearchParams()
  const [categories, setCategories] = useState([])
  const [q, setQ] = useState(params.get('q') || '')
  const [smart, setSmart] = useState(params.get('smart') === '1')
  const activeCategory = params.get('category') || ''

  useEffect(() => { api.categories().then(setCategories).catch(() => {}) }, [])
  useEffect(() => { setQ(params.get('q') || ''); setSmart(params.get('smart') === '1') }, [params])

  function search(e) {
    e.preventDefault()
    const p = new URLSearchParams()
    if (q.trim()) p.set('q', q.trim())
    if (smart && q.trim()) p.set('smart', '1')
    navigate(p.toString() ? `/?${p}` : '/')
  }

  return (
    <header className="site-header">
      <div className="topbar">
        <div className="wrap">
          <span>Free delivery on orders above ₹999</span>
          <span className="hide-sm">10-day easy returns · 12-month warranty on electronics</span>
          <button className="link-light" onClick={() => window.dispatchEvent(new CustomEvent('ss:ask', { detail: 'How can you help me?' }))}>Need help? Ask Sphere</button>
        </div>
      </div>

      <div className="mainbar">
        <div className="wrap mainbar-inner">
          <Link to="/" className="logo" aria-label="ShopSphere home">
            <svg width="34" height="34" viewBox="0 0 64 64" aria-hidden="true">
              <rect width="64" height="64" rx="15" fill="#f2a900" />
              <circle cx="32" cy="32" r="18" fill="none" stroke="#0b3d3d" strokeWidth="5" />
              <path d="M14 32h36M32 14c8 6 8 30 0 36M32 14c-8 6-8 30 0 36" fill="none" stroke="#0b3d3d" strokeWidth="3" />
            </svg>
            <span>ShopSphere</span>
          </Link>

          <form className="searchbar" onSubmit={search} role="search">
            <input value={q} onChange={(e) => setQ(e.target.value)} placeholder={smart ? 'Describe what you need, e.g. "gift for a runner"' : 'Search for products, brands and more'} aria-label="Search products" />
            <button type="button" className={`ai-toggle ${smart ? 'on' : ''}`} onClick={() => setSmart((s) => !s)} aria-pressed={smart} title="AI smart search finds products by meaning">✨ AI</button>
            <button className="search-go" aria-label="Search">Search</button>
          </form>

          <nav className="actions" aria-label="Account">
            {user ? (
              <>
                <Link to="/orders" className="act"><small>Hi, {user.name.split(' ')[0]}</small><b>My orders</b></Link>
                {user.role === 'ADMIN' && <Link to="/admin" className="act"><small>Admin</small><b>Knowledge base</b></Link>}
                <button className="act as-btn" onClick={() => { logout(); navigate('/') }}><small>Account</small><b>Log out</b></button>
              </>
            ) : (
              <>
                <Link to="/login" className="act"><small>Hello, guest</small><b>Log in</b></Link>
                <Link to="/register" className="act"><small>New here?</small><b>Sign up</b></Link>
              </>
            )}
            <Link to="/cart" className="act cart" aria-label={`Cart with ${count} items`}>
              <svg width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><circle cx="9" cy="20" r="1.5" /><circle cx="18" cy="20" r="1.5" /><path d="M2 3h3l2.6 12.4a1 1 0 0 0 1 .8h8.8a1 1 0 0 0 1-.8L20 7H6" /></svg>
              <b>Cart</b>{count > 0 && <span className="badge">{count}</span>}
            </Link>
          </nav>
        </div>
      </div>

      <nav className="catnav" aria-label="Categories">
        <div className="wrap catnav-inner">
          <Link to="/" className={!activeCategory && !params.get('q') ? 'on' : ''}>All products</Link>
          {categories.map((c) => (
            <Link key={c} to={`/?category=${encodeURIComponent(c)}`} className={activeCategory === c ? 'on' : ''}>{c}</Link>
          ))}
        </div>
      </nav>
    </header>
  )
}
