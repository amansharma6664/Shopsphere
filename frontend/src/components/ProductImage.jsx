import { useEffect, useState } from 'react'
import { categoryMeta, imageFor } from '../images.js'

// Shows the product picture; if it cannot load, draws a coloured tile with a category emoji instead.
export default function ProductImage({ product, size = 'card' }) {
  const [failed, setFailed] = useState(false)
  useEffect(() => setFailed(false), [product.id, product.imageUrl])

  if (!failed) {
    return <img className={`pimg ${size}`} src={imageFor(product)} alt={product.name} loading="lazy" onError={() => setFailed(true)} />
  }
  const { emoji, tint } = categoryMeta(product.category)
  return (
    <div className={`pimg ${size} fallback`} style={{ background: tint }} role="img" aria-label={product.name}>
      <span>{emoji}</span>
    </div>
  )
}
