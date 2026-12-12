// Single place that talks to the backend.
const BASE = (import.meta.env.VITE_API_URL || '/api').replace(/\/$/, '')

// Keep these in sync with OrderService.java
export const FREE_SHIPPING_THRESHOLD = 999
export const SHIPPING_FEE = 49

const currency = import.meta.env.VITE_CURRENCY || 'INR'
const formatter = new Intl.NumberFormat('en-IN', { style: 'currency', currency, maximumFractionDigits: 0 })
export const money = (n) => formatter.format(Number(n || 0))

export const getToken = () => localStorage.getItem('ss_token')

async function request(path, { method = 'GET', body, formData } = {}) {
  const headers = {}
  const token = getToken()
  if (token) headers.Authorization = `Bearer ${token}`
  if (body) headers['Content-Type'] = 'application/json'

  let res
  try {
    res = await fetch(BASE + path, {
      method,
      headers,
      body: formData ?? (body ? JSON.stringify(body) : undefined),
    })
  } catch {
    throw new Error('Cannot reach the server. Is the backend running?')
  }

  const text = await res.text()
  let data = null
  try { data = text ? JSON.parse(text) : null } catch { /* not JSON */ }

  if (!res.ok) {
    if (res.status === 401 && token) window.dispatchEvent(new Event('ss:unauthorized'))
    throw new Error(data?.message || `Request failed (${res.status})`)
  }
  return data
}

const qs = (params) => {
  const p = new URLSearchParams()
  Object.entries(params).forEach(([k, v]) => { if (v) p.set(k, v) })
  const s = p.toString()
  return s ? `?${s}` : ''
}

export const api = {
  // catalogue
  products: ({ category = '', q = '' } = {}) => request(`/products${qs({ category, q })}`),
  product: (id) => request(`/products/${id}`),
  categories: () => request('/categories'),
  semanticSearch: (q) => request(`/products/search${qs({ q })}`),
  // auth
  login: (body) => request('/auth/login', { method: 'POST', body }),
  register: (body) => request('/auth/register', { method: 'POST', body }),
  me: () => request('/auth/me'),
  // orders
  placeOrder: (body) => request('/orders', { method: 'POST', body }),
  orders: () => request('/orders'),
  // chatbot
  chat: (body) => request('/chat', { method: 'POST', body }),
  // admin
  knowledge: () => request('/admin/knowledge'),
  uploadKnowledge: (file) => {
    const fd = new FormData()
    fd.append('file', file)
    return request('/admin/knowledge', { method: 'POST', formData: fd })
  },
  deleteKnowledge: (name) => request(`/admin/knowledge/${encodeURIComponent(name)}`, { method: 'DELETE' }),
}
