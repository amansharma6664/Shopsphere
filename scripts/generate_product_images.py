#!/usr/bin/env python3
"""
Draws a flat illustration (SVG) for every demo product -> frontend/public/products/<slug>.svg
The web app finds an image by slugifying the product name (see frontend/src/images.js), so adding a
product named "Foo Bar" only needs a file called foo-bar.svg (or set imageUrl on the product).

    python scripts/generate_product_images.py
"""
import re
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "frontend/public/products"
OUT.mkdir(parents=True, exist_ok=True)

def slug(name):
    return re.sub(r"^-+|-+$", "", re.sub(r"[^a-z0-9]+", "-", name.lower()))

BG = {  # category -> gradient start, end, decoration colour
    "Electronics": ("#e4eeff", "#b4c9f4", "#ffffff"),
    "Fashion": ("#ffe9dd", "#f6bfa3", "#ffffff"),
    "Home & Kitchen": ("#e4f5e9", "#a9d9b8", "#ffffff"),
    "Sports & Fitness": ("#fff3cf", "#f3cf70", "#ffffff"),
    "Books": ("#efe4fb", "#c7aeea", "#ffffff"),
    "Beauty & Personal Care": ("#fee6f0", "#f3b0cb", "#ffffff"),
}
FONT = 'font-family="Segoe UI, Helvetica, Arial, sans-serif"'

def wrap(category, body):
    a, b, d = BG[category]
    return f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 600 450" role="img">
<defs>
<linearGradient id="bg" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="{a}"/><stop offset="1" stop-color="{b}"/></linearGradient>
<linearGradient id="scr" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stop-color="#2d6cdf"/><stop offset="1" stop-color="#8a4fd8"/></linearGradient>
<filter id="sh" x="-20%" y="-20%" width="140%" height="150%"><feDropShadow dx="0" dy="12" stdDeviation="11" flood-color="#0b2a2a" flood-opacity=".28"/></filter>
</defs>
<rect width="600" height="450" fill="url(#bg)"/>
<circle cx="500" cy="80" r="130" fill="{d}" opacity=".35"/><circle cx="70" cy="390" r="110" fill="{d}" opacity=".3"/><circle cx="545" cy="365" r="40" fill="{d}" opacity=".35"/>
<ellipse cx="300" cy="392" rx="175" ry="17" fill="#0b2a2a" opacity=".14"/>
<g filter="url(#sh)">{body}</g>
</svg>'''

P = {}  # name -> (category, body)

P["Aero Pro Wireless Earbuds"] = ("Electronics", '''
<rect x="200" y="238" width="200" height="130" rx="58" fill="#f7f9fc" stroke="#cbd4e0" stroke-width="3"/>
<path d="M203 290 H397" stroke="#cbd4e0" stroke-width="3"/><circle cx="300" cy="332" r="6" fill="#2fbf71"/>
<g transform="translate(246 172) rotate(-12)"><ellipse rx="38" ry="44" fill="#fff" stroke="#c4cedb" stroke-width="3"/><ellipse cx="-7" cy="-5" rx="14" ry="19" fill="#e3e9f3"/><rect x="14" y="24" width="17" height="72" rx="8.5" fill="#fff" stroke="#c4cedb" stroke-width="3"/></g>
<g transform="translate(354 172) rotate(12) scale(-1 1)"><ellipse rx="38" ry="44" fill="#fff" stroke="#c4cedb" stroke-width="3"/><ellipse cx="-7" cy="-5" rx="14" ry="19" fill="#e3e9f3"/><rect x="14" y="24" width="17" height="72" rx="8.5" fill="#fff" stroke="#c4cedb" stroke-width="3"/></g>''')

P["PulseFit Smartwatch S2"] = ("Electronics", f'''
<rect x="252" y="40" width="96" height="372" rx="32" fill="#2b3440"/>
<g fill="#4a5666"><circle cx="300" cy="372" r="5"/><circle cx="300" cy="388" r="5"/><circle cx="300" cy="64" r="5"/></g>
<rect x="212" y="128" width="176" height="196" rx="46" fill="#171d26" stroke="#4b5766" stroke-width="6"/>
<rect x="388" y="196" width="11" height="38" rx="5" fill="#4b5766"/>
<rect x="225" y="141" width="150" height="170" rx="34" fill="#0b1622"/>
<circle cx="300" cy="226" r="56" fill="none" stroke="#1d3a37" stroke-width="11"/>
<circle cx="300" cy="226" r="56" fill="none" stroke="#35d0a5" stroke-width="11" stroke-linecap="round" stroke-dasharray="250 352" transform="rotate(-90 300 226)"/>
<text x="300" y="237" text-anchor="middle" fill="#fff" font-size="32" font-weight="700" {FONT}>10:09</text>
<text x="300" y="168" text-anchor="middle" fill="#8aa1b8" font-size="13" {FONT}>THU 9</text>
<text x="300" y="290" text-anchor="middle" fill="#ff6b6b" font-size="14" font-weight="600" {FONT}>72 bpm</text>''')

P["VoltCharge 65W GaN Charger"] = ("Electronics", f'''
<path d="M300 300 C380 330 440 360 470 330" stroke="#2b3440" stroke-width="10" fill="none" stroke-linecap="round"/>
<rect x="262" y="94" width="14" height="40" rx="3" fill="#aab4c2"/><rect x="324" y="94" width="14" height="40" rx="3" fill="#aab4c2"/>
<rect x="212" y="130" width="176" height="176" rx="28" fill="#fafbfc" stroke="#d1d8e2" stroke-width="3"/>
<text x="300" y="198" text-anchor="middle" fill="#1e2a3a" font-size="44" font-weight="800" {FONT}>65W</text>
<text x="300" y="224" text-anchor="middle" fill="#6c7a8c" font-size="14" letter-spacing="2" {FONT}>GaN FAST CHARGE</text>
<rect x="236" y="250" width="42" height="15" rx="7.5" fill="#1f2631"/><rect x="288" y="250" width="42" height="15" rx="7.5" fill="#1f2631"/>
<rect x="340" y="246" width="30" height="22" rx="3" fill="#1f2631"/>''')

P["Nimbus 20000mAh Power Bank"] = ("Electronics", f'''
<path d="M424 252 C470 252 480 330 520 322" stroke="#1b2433" stroke-width="9" fill="none" stroke-linecap="round"/>
<rect x="176" y="146" width="250" height="136" rx="26" fill="#33425a"/>
<rect x="176" y="146" width="250" height="40" rx="26" fill="#3d4e69"/>
<rect x="424" y="200" width="14" height="32" rx="4" fill="#161e2b"/>
<g fill="#35d0a5"><rect x="204" y="206" width="30" height="14" rx="4"/><rect x="242" y="206" width="30" height="14" rx="4"/><rect x="280" y="206" width="30" height="14" rx="4"/></g><rect x="318" y="206" width="30" height="14" rx="4" fill="#52627c"/>
<text x="204" y="262" fill="#cfd9e8" font-size="20" font-weight="700" {FONT}>20000 mAh</text>''')

P["ClearView 27-inch 4K Monitor"] = ("Electronics", f'''
<path d="M278 296 h44 l14 56 h-72z" fill="#9aa6b5"/><rect x="232" y="350" width="136" height="16" rx="8" fill="#7d8999"/>
<rect x="124" y="84" width="352" height="218" rx="16" fill="#1b232f"/>
<rect x="137" y="97" width="326" height="192" rx="8" fill="url(#scr)"/>
<rect x="160" y="120" width="120" height="78" rx="8" fill="#fff" opacity=".9"/><rect x="292" y="120" width="150" height="34" rx="8" fill="#fff" opacity=".55"/><rect x="292" y="164" width="150" height="34" rx="8" fill="#fff" opacity=".35"/>
<rect x="160" y="212" width="282" height="56" rx="8" fill="#0b1622" opacity=".35"/>
<text x="300" y="248" text-anchor="middle" fill="#fff" font-size="26" font-weight="800" {FONT}>4K  UHD</text>''')

P["Urban Trail Running Shoes"] = ("Fashion", '''
<path d="M104 322 Q104 350 140 352 L452 352 Q506 352 506 320 L506 306 L104 306 Z" fill="#fff" stroke="#e3e6ea" stroke-width="3"/>
<path d="M104 322 H506" stroke="#f0a58b" stroke-width="5"/>
<path d="M118 306 L118 232 Q118 204 150 198 L214 186 Q250 140 304 168 L336 196 Q410 208 458 258 Q506 282 506 306 Z" fill="#ff6b4a"/>
<path d="M118 306 L118 262 Q170 282 240 270 Q330 250 390 286 Q450 296 506 306 Z" fill="#ff8a6e"/>
<path d="M214 186 Q232 232 290 224" fill="none" stroke="#fff" stroke-width="5" opacity=".9"/>
<g stroke="#fff" stroke-width="6" stroke-linecap="round"><path d="M266 176 l24 22"/><path d="M286 166 l28 24"/><path d="M308 168 l26 22"/></g>
<path d="M150 262 Q190 232 250 250" fill="none" stroke="#fff" stroke-width="7" stroke-linecap="round" opacity=".75"/>
<path d="M140 220 h40" stroke="#c94a2d" stroke-width="10" stroke-linecap="round"/>''')

P["Classic Fit Cotton Shirt"] = ("Fashion", '''
<path d="M204 108 L256 84 Q300 118 344 84 L396 108 L474 176 L430 218 L396 192 L396 350 L204 350 L204 192 L170 218 L126 176 Z" fill="#7db0e6"/>
<path d="M204 192 L204 350 L396 350 L396 192" fill="#6aa1dc" opacity=".5"/>
<path d="M256 84 L300 150 L266 162 L238 104 Z M344 84 L300 150 L334 162 L362 104 Z" fill="#fff"/>
<rect x="291" y="150" width="18" height="200" fill="#6aa1dc"/>
<g fill="#fff"><circle cx="300" cy="182" r="5"/><circle cx="300" cy="222" r="5"/><circle cx="300" cy="262" r="5"/><circle cx="300" cy="302" r="5"/></g>
<rect x="334" y="226" width="42" height="40" rx="4" fill="#6aa1dc"/>''')

P["StormShield Rain Jacket"] = ("Fashion", '''
<path d="M205 134 L256 104 Q300 136 344 104 L395 134 L458 332 L398 348 L398 362 L202 362 L202 348 L142 332 Z" fill="#f5b800"/>
<path d="M238 108 Q300 14 362 108 Q300 140 238 108 Z" fill="#dca000"/><path d="M262 104 Q300 54 338 104 Q300 124 262 104Z" fill="#b98300"/>
<rect x="294" y="128" width="12" height="234" fill="#c99200"/><g fill="#fff6d1"><rect x="296" y="150" width="8" height="10"/><rect x="296" y="186" width="8" height="10"/><rect x="296" y="222" width="8" height="10"/><rect x="296" y="258" width="8" height="10"/><rect x="296" y="294" width="8" height="10"/></g>
<rect x="226" y="262" width="52" height="46" rx="6" fill="#dca000"/><rect x="322" y="262" width="52" height="46" rx="6" fill="#dca000"/>
<g fill="#4fa3e8"><path d="M110 96 q9 15 0 24 q-9 -9 0 -24z"/><path d="M500 140 q9 15 0 24 q-9 -9 0 -24z"/><path d="M80 210 q7 12 0 19 q-7 -7 0 -19z"/><path d="M520 250 q7 12 0 19 q-7 -7 0 -19z"/></g>''')

P["Everyday Canvas Backpack 25L"] = ("Fashion", '''
<path d="M268 116 q32 -56 64 0" fill="none" stroke="#2c4d41" stroke-width="13" stroke-linecap="round"/>
<rect x="180" y="190" width="18" height="150" rx="9" fill="#2c4d41"/><rect x="402" y="190" width="18" height="150" rx="9" fill="#2c4d41"/>
<rect x="198" y="108" width="204" height="262" rx="66" fill="#3f6b5b"/>
<path d="M210 172 Q300 214 390 172 L390 142 Q300 186 210 142 Z" fill="#2c4d41"/>
<rect x="222" y="236" width="156" height="110" rx="30" fill="#52876f"/><path d="M232 262 H368" stroke="#2c4d41" stroke-width="5"/><rect x="288" y="256" width="24" height="16" rx="4" fill="#e8a23a"/>
<rect x="288" y="178" width="24" height="30" rx="5" fill="#e8a23a"/>''')

P["BrewMaster Electric Kettle 1.8L"] = ("Home & Kitchen", '''
<path d="M382 196 L448 150 L460 168 L388 232 Z" fill="#cdd5df"/>
<path d="M216 360 L226 180 Q228 152 254 152 L346 152 Q372 152 374 180 L384 360 Z" fill="#d5dce5"/>
<path d="M236 190 L246 350" stroke="#fff" stroke-width="14" stroke-linecap="round" opacity=".7"/>
<rect x="238" y="124" width="124" height="34" rx="14" fill="#2b3440"/><rect x="284" y="104" width="32" height="24" rx="10" fill="#2b3440"/>
<path d="M222 196 Q146 206 156 276 Q162 328 222 334" fill="none" stroke="#2b3440" stroke-width="18" stroke-linecap="round"/>
<rect x="196" y="352" width="208" height="28" rx="12" fill="#2b3440"/><circle cx="300" cy="366" r="5" fill="#35d0a5"/>
<rect x="252" y="236" width="96" height="10" rx="5" fill="#9aa6b5"/><text x="300" y="278" text-anchor="middle" fill="#6a7686" font-size="22" font-weight="700" ''' + FONT + '''>1.8 L</text>''')

P["ChefEdge Non-Stick Cookware Set (5 pcs)"] = ("Home & Kitchen", '''
<rect x="64" y="296" width="110" height="22" rx="11" fill="#2a2f36"/>
<rect x="334" y="206" width="148" height="134" rx="14" fill="#8e98a6"/><rect x="334" y="206" width="148" height="30" rx="8" fill="#a5afbc"/>
<rect x="312" y="226" width="26" height="16" rx="7" fill="#2a2f36"/><rect x="478" y="226" width="26" height="16" rx="7" fill="#2a2f36"/>
<path d="M322 208 Q408 118 494 208 Z" fill="#d6ecf7" stroke="#8e98a6" stroke-width="5" opacity=".95"/><circle cx="408" cy="148" r="11" fill="#2a2f36"/>
<ellipse cx="236" cy="320" rx="112" ry="44" fill="#2a2f36"/><ellipse cx="236" cy="312" rx="92" ry="31" fill="#4a525e"/><ellipse cx="236" cy="308" rx="62" ry="19" fill="#3a414b"/>''')

P["AirPure HEPA Air Purifier"] = ("Home & Kitchen", f'''
<rect x="212" y="64" width="176" height="300" rx="34" fill="#f4f7f9" stroke="#d2dae2" stroke-width="3"/>
<g stroke="#cfd7e0" stroke-width="4" stroke-linecap="round"><path d="M240 92 H360"/><path d="M240 106 H360"/><path d="M240 120 H360"/></g>
<circle cx="300" cy="238" r="76" fill="#e4ebf1" stroke="#c4cdd8" stroke-width="3"/>
<circle cx="300" cy="238" r="58" fill="none" stroke="#c4cdd8" stroke-width="3"/><circle cx="300" cy="238" r="40" fill="none" stroke="#c4cdd8" stroke-width="3"/><circle cx="300" cy="238" r="22" fill="#d3dbe4"/>
<rect x="262" y="138" width="76" height="26" rx="9" fill="#1c2a33"/><text x="300" y="157" text-anchor="middle" fill="#46e6a4" font-size="15" font-weight="700" {FONT}>AQI 12</text>
<circle cx="238" cy="338" r="5" fill="#35d0a5"/><rect x="258" y="333" width="104" height="10" rx="5" fill="#d3dbe4"/>
<g fill="none" stroke="#8fcfa8" stroke-width="5" stroke-linecap="round" opacity=".9"><path d="M410 150 q30 -14 60 0"/><path d="M416 186 q30 -14 60 0"/><path d="M410 222 q30 -14 60 0"/></g>''')

P["CozyNest Memory Foam Pillow (Set of 2)"] = ("Home & Kitchen", '''
<path d="M146 196 Q300 128 454 196 Q474 270 444 304 Q300 354 156 304 Q126 266 146 196 Z" fill="#aec4ea"/>
<path d="M126 276 Q288 214 440 274 Q470 336 432 370 Q288 414 138 370 Q100 334 126 276 Z" fill="#eef3fc" stroke="#9fb4da" stroke-width="3"/>
<path d="M148 290 Q288 240 424 290" fill="none" stroke="#9fb4da" stroke-width="3" stroke-dasharray="7 6"/>
<path d="M150 342 Q288 392 420 340" fill="none" stroke="#c4d3ee" stroke-width="4"/>''')

P["FlexGrip Yoga Mat 6mm"] = ("Sports & Fitness", '''
<rect x="206" y="132" width="214" height="196" fill="#7a5cc7"/>
<ellipse cx="420" cy="230" rx="30" ry="98" fill="#6247b2"/>
<rect x="300" y="132" width="26" height="196" fill="#2b3440"/><rect x="300" y="132" width="26" height="40" fill="#3b4656"/>
<ellipse cx="206" cy="230" rx="30" ry="98" fill="#8e72dc"/>
<g fill="none" stroke="#6247b2" stroke-width="7"><ellipse cx="206" cy="230" rx="22" ry="80"/><ellipse cx="206" cy="230" rx="14" ry="60"/><ellipse cx="206" cy="230" rx="7" ry="38"/></g>
<path d="M240 162 H292 M338 162 H400" stroke="#9d85e8" stroke-width="6" stroke-linecap="round"/>''')

P["IronCore Adjustable Dumbbells (20 kg)"] = ("Sports & Fitness", f'''
<g transform="rotate(-10 300 230)">
<rect x="134" y="216" width="332" height="26" rx="13" fill="#a3aebc"/>
<g stroke="#8995a5" stroke-width="2"><path d="M230 218 v22 M240 218 v22 M250 218 v22 M350 218 v22 M360 218 v22 M370 218 v22"/></g>
<rect x="104" y="146" width="38" height="166" rx="12" fill="#2f3743"/><rect x="144" y="168" width="30" height="122" rx="10" fill="#444e5c"/>
<rect x="458" y="146" width="38" height="166" rx="12" fill="#2f3743"/><rect x="426" y="168" width="30" height="122" rx="10" fill="#444e5c"/>
<circle cx="123" cy="229" r="10" fill="#f2a900"/><circle cx="477" cy="229" r="10" fill="#f2a900"/>
<text x="300" y="206" text-anchor="middle" fill="#2f3743" font-size="18" font-weight="800" {FONT}>20 KG</text></g>''')

P["The Pragmatic Coder"] = ("Books", f'''
<rect x="402" y="78" width="14" height="296" rx="3" fill="#f3efe6"/>
<rect x="190" y="70" width="216" height="304" rx="10" fill="#17323f"/><rect x="190" y="70" width="24" height="304" rx="10" fill="#0e2230"/>
<text x="312" y="152" text-anchor="middle" fill="#f2a900" font-size="74" font-weight="800" {FONT}>&lt;/&gt;</text>
<g fill="#e8f0f2" font-weight="800" {FONT}><text x="312" y="236" text-anchor="middle" font-size="25">THE</text><text x="312" y="268" text-anchor="middle" font-size="27">PRAGMATIC</text><text x="312" y="300" text-anchor="middle" font-size="27">CODER</text></g>
<rect x="250" y="324" width="124" height="5" rx="2.5" fill="#f2a900"/>''')

P["Spice Route: Regional Indian Cooking"] = ("Books", f'''
<rect x="402" y="78" width="14" height="296" rx="3" fill="#f3efe6"/>
<rect x="190" y="70" width="216" height="304" rx="10" fill="#b4472b"/><rect x="190" y="70" width="24" height="304" rx="10" fill="#8f3720"/>
<circle cx="312" cy="170" r="62" fill="#f6e3c0"/><circle cx="312" cy="170" r="48" fill="#e0a23a"/>
<g><circle cx="296" cy="160" r="12" fill="#c8321f"/><circle cx="326" cy="156" r="12" fill="#e8c23a"/><circle cx="318" cy="184" r="12" fill="#5c8a3a"/><circle cx="294" cy="186" r="10" fill="#7a3b1a"/></g>
<g fill="#fff3dc" font-weight="800" {FONT}><text x="312" y="278" text-anchor="middle" font-size="32">SPICE</text><text x="312" y="312" text-anchor="middle" font-size="32">ROUTE</text></g>
<text x="312" y="340" text-anchor="middle" fill="#f6d9a8" font-size="10.5" letter-spacing="1" {FONT}>REGIONAL INDIAN COOKING</text>''')

P["GlowRoot Vitamin C Face Serum 30ml"] = ("Beauty & Personal Care", f'''
<path d="M276 172 Q300 62 324 172 Z" fill="#e2dccf"/><rect x="266" y="168" width="68" height="40" rx="7" fill="#262626"/>
<rect x="228" y="204" width="144" height="166" rx="30" fill="#f0a63a"/><rect x="238" y="214" width="26" height="146" rx="13" fill="#fff" opacity=".28"/>
<rect x="246" y="254" width="108" height="78" rx="9" fill="#fffaf0"/>
<text x="300" y="288" text-anchor="middle" fill="#c9780a" font-size="34" font-weight="800" {FONT}>C</text><text x="300" y="312" text-anchor="middle" fill="#6b5a3a" font-size="12" letter-spacing="1.5" {FONT}>VITAMIN C SERUM</text>
<path d="M440 120 q10 18 0 30 q-10 -12 0 -30z" fill="#f0a63a"/><path d="M160 170 q8 14 0 24 q-8 -10 0 -24z" fill="#f0a63a" opacity=".8"/>''')

P["SilkTouch Electric Trimmer"] = ("Beauty & Personal Care", '''
<g transform="rotate(-32 300 230)">
<rect x="130" y="192" width="250" height="76" rx="34" fill="#232a33"/><rect x="130" y="192" width="250" height="28" rx="28" fill="#313a46"/>
<rect x="372" y="200" width="70" height="60" rx="8" fill="#cfd6df"/>
<g stroke="#8d97a5" stroke-width="3"><path d="M392 200 v60 M404 200 v60 M416 200 v60 M428 200 v60"/></g>
<circle cx="196" cy="230" r="12" fill="#f2a900"/><rect x="236" y="224" width="80" height="12" rx="6" fill="#3d4756"/>
</g>''')

if __name__ == "__main__":
    for name, (cat, body) in P.items():
        (OUT / f"{slug(name)}.svg").write_text(wrap(cat, body), encoding="utf-8")
    print(f"wrote {len(P)} images to {OUT}")
