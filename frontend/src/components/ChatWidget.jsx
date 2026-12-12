import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { api, money } from '../api.js'

const GREETING = {
  role: 'assistant',
  greeting: true,
  content: "Hi, I'm Sphere. Ask me about products, delivery, returns, warranty, or your orders. Hindi and Hinglish are fine too.",
}
const SUGGESTIONS = [
  "What's your return policy?",
  'Suggest a gift under Rs. 2000',
  'How long does delivery take?',
  'Where is my order?',
]

// Tiny formatter: **bold** and line breaks (models love both).
function Text({ text }) {
  return text.split('\n').map((line, i) => (
    <p key={i}>
      {line.split(/(\*\*[^*]+\*\*)/g).map((part, j) =>
        part.startsWith('**') && part.endsWith('**') ? <strong key={j}>{part.slice(2, -2)}</strong> : part)}
    </p>
  ))
}

export default function ChatWidget() {
  const [open, setOpen] = useState(false)
  const [messages, setMessages] = useState([GREETING])
  const [input, setInput] = useState('')
  const [busy, setBusy] = useState(false)
  const [pending, setPending] = useState(null)
  const endRef = useRef(null)

  useEffect(() => { endRef.current?.scrollIntoView({ behavior: 'smooth' }) }, [messages, busy, open])

  // Other pages can open the chat with a ready-made question: window.dispatchEvent(new CustomEvent('ss:ask', {detail: '...'}))
  useEffect(() => {
    const onAsk = (e) => { setOpen(true); setPending(e.detail) }
    window.addEventListener('ss:ask', onAsk)
    return () => window.removeEventListener('ss:ask', onAsk)
  }, [])

  useEffect(() => {
    if (pending) { send(pending); setPending(null) }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [pending])

  async function send(text) {
    const message = (text ?? input).trim()
    if (!message || busy) return
    const history = messages.filter((m) => !m.greeting && !m.error).slice(-8).map((m) => ({ role: m.role, content: m.content }))
    setMessages((m) => [...m, { role: 'user', content: message }])
    setInput('')
    setBusy(true)
    try {
      const res = await api.chat({ message, history })
      setMessages((m) => [...m, { role: 'assistant', content: res.answer, products: res.products, sources: res.sources }])
    } catch (e) {
      setMessages((m) => [...m, { role: 'assistant', content: e.message, error: true }])
    } finally {
      setBusy(false)
    }
  }

  return (
    <>
      {!open && (
        <button className="chat-fab" onClick={() => setOpen(true)} aria-label="Open chat assistant">
          <span aria-hidden="true">💬</span> Ask Sphere
        </button>
      )}
      {open && (
        <section className="chat" aria-label="Chat assistant">
          <header className="chat-head">
            <div>
              <strong>Sphere</strong>
              <span className="muted-light">AI shopping assistant</span>
            </div>
            <button className="icon-btn" onClick={() => setOpen(false)} aria-label="Close chat">✕</button>
          </header>

          <div className="chat-body">
            {messages.map((m, i) => (
              <div key={i} className={`msg ${m.role}${m.error ? ' error' : ''}`}>
                <div className="bubble"><Text text={m.content} /></div>
                {m.products?.length > 0 && (
                  <div className="chat-products">
                    {m.products.map((p) => (
                      <Link key={p.id} to={`/product/${p.id}`} className="chat-product" onClick={() => setOpen(false)}>
                        <span>{p.name}</span>
                        <strong>{money(p.price)}</strong>
                      </Link>
                    ))}
                  </div>
                )}
                {m.sources?.length > 0 && <p className="sources">📄 {m.sources.join(', ')}</p>}
              </div>
            ))}
            {messages.length === 1 && (
              <div className="chips">
                {SUGGESTIONS.map((s) => <button key={s} className="chip" onClick={() => send(s)}>{s}</button>)}
              </div>
            )}
            {busy && <div className="msg assistant"><div className="bubble typing">Sphere is thinking…</div></div>}
            <div ref={endRef} />
          </div>

          <form className="chat-input" onSubmit={(e) => { e.preventDefault(); send() }}>
            <input value={input} onChange={(e) => setInput(e.target.value)} placeholder="Type your question…" maxLength={1000} aria-label="Your message" />
            <button className="btn accent" disabled={busy || !input.trim()}>Send</button>
          </form>
        </section>
      )}
    </>
  )
}
