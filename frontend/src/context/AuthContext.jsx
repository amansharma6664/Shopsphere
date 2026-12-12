import { createContext, useContext, useEffect, useState } from 'react'
import { api, getToken } from '../api.js'

const AuthCtx = createContext(null)
export const useAuth = () => useContext(AuthCtx)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try { return JSON.parse(localStorage.getItem('ss_user') || 'null') } catch { return null }
  })
  const [loading, setLoading] = useState(!!getToken())

  function clear() {
    localStorage.removeItem('ss_token')
    localStorage.removeItem('ss_user')
    setUser(null)
  }

  function persist({ token, user: u }) {
    localStorage.setItem('ss_token', token)
    localStorage.setItem('ss_user', JSON.stringify(u))
    setUser(u)
    return u
  }

  // Validate the stored token once on load; log out if it has expired.
  useEffect(() => {
    if (!getToken()) { setLoading(false); return }
    api.me()
      .then((u) => { setUser(u); localStorage.setItem('ss_user', JSON.stringify(u)) })
      .catch(clear)
      .finally(() => setLoading(false))
    window.addEventListener('ss:unauthorized', clear)
    return () => window.removeEventListener('ss:unauthorized', clear)
  }, [])

  const value = {
    user,
    loading,
    login: async (email, password) => persist(await api.login({ email, password })),
    register: async (name, email, password) => persist(await api.register({ name, email, password })),
    logout: clear,
  }
  return <AuthCtx.Provider value={value}>{children}</AuthCtx.Provider>
}
