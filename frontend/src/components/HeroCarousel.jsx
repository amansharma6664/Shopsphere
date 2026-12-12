import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { slug } from '../images.js'

const SLIDES = [
  { tone: 'ink', kicker: 'Electronics', title: 'Sound, power and screens that keep up with you', text: 'Noise-cancelling earbuds, smartwatches, fast chargers and 4K monitors.', cta: 'Shop electronics', to: '/?category=Electronics', img: 'aero-pro-wireless-earbuds' },
  { tone: 'moss', kicker: 'Home & Kitchen', title: 'Cleaner air, better sleep, easier cooking', text: 'HEPA purifiers, memory-foam pillows, kettles and non-stick cookware.', cta: 'Upgrade your home', to: '/?category=Home%20%26%20Kitchen', img: 'airpure-hepa-air-purifier' },
  { tone: 'sun', kicker: 'Sports & Fitness', title: 'Start moving. Free delivery above ₹999.', text: 'Adjustable dumbbells, yoga mats and trail-ready running shoes.', cta: 'Get fit', to: '/?category=Sports%20%26%20Fitness', img: 'ironcore-adjustable-dumbbells-20-kg' },
]

export default function HeroCarousel() {
  const [i, setI] = useState(0)
  const [paused, setPaused] = useState(false)

  useEffect(() => {
    if (paused || window.matchMedia('(prefers-reduced-motion: reduce)').matches) return
    const t = setInterval(() => setI((n) => (n + 1) % SLIDES.length), 6000)
    return () => clearInterval(t)
  }, [paused])

  return (
    <section className="hero" onMouseEnter={() => setPaused(true)} onMouseLeave={() => setPaused(false)} aria-roledescription="carousel" aria-label="Featured offers">
      {SLIDES.map((s, n) => (
        <div key={s.title} className={`slide tone-${s.tone} ${n === i ? 'active' : ''}`} aria-hidden={n !== i}>
          <div className="wrap slide-inner">
            <div className="slide-copy">
              <p className="kicker">{s.kicker}</p>
              <h1>{s.title}</h1>
              <p>{s.text}</p>
              <Link to={s.to} className="btn accent big" tabIndex={n === i ? 0 : -1}>{s.cta}</Link>
            </div>
            <div className="slide-art"><img src={`/products/${slug(s.img)}.svg`} alt="" /></div>
          </div>
        </div>
      ))}
      <button className="hero-nav prev" onClick={() => setI((i + SLIDES.length - 1) % SLIDES.length)} aria-label="Previous slide">‹</button>
      <button className="hero-nav next" onClick={() => setI((i + 1) % SLIDES.length)} aria-label="Next slide">›</button>
      <div className="dots">
        {SLIDES.map((s, n) => <button key={n} className={n === i ? 'on' : ''} onClick={() => setI(n)} aria-label={`Go to slide ${n + 1}`} />)}
      </div>
    </section>
  )
}
