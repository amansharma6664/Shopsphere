import { Navigate, Route, Routes, useLocation } from 'react-router-dom'
import Navbar from './components/Navbar.jsx'
import Footer from './components/Footer.jsx'
import ChatWidget from './components/ChatWidget.jsx'
import Home from './pages/Home.jsx'
import ProductDetail from './pages/ProductDetail.jsx'
import Cart from './pages/Cart.jsx'
import AuthPage from './pages/AuthPage.jsx'
import Orders from './pages/Orders.jsx'
import Admin from './pages/Admin.jsx'
import { useAuth } from './context/AuthContext.jsx'

function RequireAuth({ children, admin = false }) {
  const { user, loading } = useAuth()
  const location = useLocation()
  if (loading) return <p className="muted">Loading...</p>
  if (!user) return <Navigate to="/login" state={{ from: location.pathname }} replace />
  if (admin && user.role !== 'ADMIN') return <Navigate to="/" replace />
  return children
}

const Page = ({ children }) => <div className="wrap page">{children}</div>

function NotFound() {
  return <div className="empty"><h2>Page not found</h2><p>The page you are looking for does not exist.</p></div>
}

export default function App() {
  return (
    <div className="shell">
      <Navbar />
      <main>
        <Routes>
          <Route path="/" element={<Home />} />
          <Route path="/product/:id" element={<Page><ProductDetail /></Page>} />
          <Route path="/cart" element={<Page><Cart /></Page>} />
          <Route path="/login" element={<Page><AuthPage mode="login" /></Page>} />
          <Route path="/register" element={<Page><AuthPage mode="register" /></Page>} />
          <Route path="/orders" element={<Page><RequireAuth><Orders /></RequireAuth></Page>} />
          <Route path="/admin" element={<Page><RequireAuth admin><Admin /></RequireAuth></Page>} />
          <Route path="*" element={<Page><NotFound /></Page>} />
        </Routes>
      </main>
      <Footer />
      <ChatWidget />
    </div>
  )
}
