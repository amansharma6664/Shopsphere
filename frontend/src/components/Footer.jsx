import { Link } from 'react-router-dom'

export default function Footer() {
  const ask = (detail) => () => window.dispatchEvent(new CustomEvent('ss:ask', { detail }))
  return (
    <footer className="site-footer">
      <button className="to-top" onClick={() => window.scrollTo({ top: 0, behavior: 'smooth' })}>Back to top</button>
      <div className="wrap foot-grid">
        <div>
          <h4>ShopSphere</h4>
          <p>Genuine products, honest prices and an AI assistant that actually knows our policies. Delivering across India.</p>
        </div>
        <div>
          <h4>Shop</h4>
          <Link to="/?category=Electronics">Electronics</Link>
          <Link to="/?category=Fashion">Fashion</Link>
          <Link to="/?category=Home%20%26%20Kitchen">Home &amp; Kitchen</Link>
          <Link to="/?category=Books">Books</Link>
        </div>
        <div>
          <h4>Help</h4>
          <button onClick={ask('What is your return policy?')}>Returns &amp; refunds</button>
          <button onClick={ask('How long does delivery take?')}>Shipping &amp; delivery</button>
          <button onClick={ask('What is the warranty on electronics?')}>Warranty</button>
          <Link to="/orders">Track an order</Link>
        </div>
        <div>
          <h4>Contact</h4>
          <p>support@shopsphere.example<br />1800-000-1234<br />Mon–Sat 9 AM – 9 PM IST</p>
        </div>
      </div>
      <div className="foot-bottom"><div className="wrap">ShopSphere is a demo store. Payments are simulated and no real orders are shipped.</div></div>
    </footer>
  )
}
