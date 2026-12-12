import { useEffect, useRef, useState } from 'react'
import { api } from '../api.js'

export default function Admin() {
  const [docs, setDocs] = useState([])
  const [busy, setBusy] = useState(false)
  const [message, setMessage] = useState(null) // {type, text}
  const fileRef = useRef(null)

  const load = () => api.knowledge().then(setDocs).catch((e) => setMessage({ type: 'error', text: e.message }))
  useEffect(() => { load() }, [])

  async function upload(e) {
    e.preventDefault()
    const file = fileRef.current?.files?.[0]
    if (!file) return
    setBusy(true); setMessage(null)
    try {
      const res = await api.uploadKnowledge(file)
      setMessage({ type: 'ok', text: `Indexed ${res.name} (${res.chunks} chunks). Sphere can use it right now.` })
      fileRef.current.value = ''
      load()
    } catch (err) {
      setMessage({ type: 'error', text: err.message })
    } finally {
      setBusy(false)
    }
  }

  async function remove(name) {
    if (!window.confirm(`Remove ${name} from the knowledge base?`)) return
    try { await api.deleteKnowledge(name); load() } catch (err) { setMessage({ type: 'error', text: err.message }) }
  }

  return (
    <>
      <h1>Chatbot knowledge base</h1>
      <p className="muted">Upload PDFs (policies, manuals, FAQs). Sphere reads them, stores their meaning as vectors in MySQL, and uses them to answer customers.</p>

      <form onSubmit={upload} className="card upload">
        <input ref={fileRef} type="file" accept="application/pdf,.pdf" required />
        <button className="btn" disabled={busy}>{busy ? 'Indexing…' : 'Upload and index'}</button>
      </form>
      {message && <p className={`alert ${message.type}`}>{message.text}</p>}

      <h2>Indexed documents</h2>
      {docs.length === 0 ? <p className="muted">No documents yet.</p> : (
        <table className="table">
          <thead><tr><th>Document</th><th>Chunks</th><th /></tr></thead>
          <tbody>
            {docs.map((d) => (
              <tr key={d.name}>
                <td>{d.name}</td>
                <td>{d.chunks}</td>
                <td><button className="link danger" onClick={() => remove(d.name)}>Remove</button></td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
      <p className="muted small">Documents that ship inside the app (backend/src/main/resources/knowledge) are re-indexed at every start; remove them from that folder to delete them permanently.</p>
    </>
  )
}
