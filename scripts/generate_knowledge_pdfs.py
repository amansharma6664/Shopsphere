#!/usr/bin/env python3
"""
Generates the sample ShopSphere company PDFs used by the chatbot (RAG knowledge base).

    pip install reportlab
    python scripts/generate_knowledge_pdfs.py

Output goes to backend/src/main/resources/knowledge/. Edit the text below, re-run, restart the
backend, and the changed documents are re-indexed automatically.
Facts here (free shipping above Rs. 999, Rs. 49 fee, 10-day returns ...) match the shop's real
behaviour in OrderService.java.
"""
from pathlib import Path
from reportlab.lib.pagesizes import A4
from reportlab.lib.styles import ParagraphStyle, getSampleStyleSheet
from reportlab.lib.units import mm
from reportlab.lib import colors
from reportlab.platypus import ListFlowable, ListItem, Paragraph, SimpleDocTemplate, Spacer

OUT = Path(__file__).resolve().parent.parent / "backend/src/main/resources/knowledge"
OUT.mkdir(parents=True, exist_ok=True)

ss = getSampleStyleSheet()
TITLE = ParagraphStyle("T", parent=ss["Title"], fontSize=22, leading=26, textColor=colors.HexColor("#0b3d3d"), spaceAfter=4)
SUB = ParagraphStyle("S", parent=ss["Normal"], fontSize=9.5, textColor=colors.HexColor("#5b6770"), spaceAfter=14)
H = ParagraphStyle("H", parent=ss["Heading2"], fontSize=13.5, textColor=colors.HexColor("#0b3d3d"), spaceBefore=12, spaceAfter=5)
P = ParagraphStyle("P", parent=ss["Normal"], fontSize=10.5, leading=15, spaceAfter=6)


def build(filename, title, subtitle, sections):
    doc = SimpleDocTemplate(str(OUT / filename), pagesize=A4, title=title, author="ShopSphere Retail Pvt. Ltd.",
                            leftMargin=22 * mm, rightMargin=22 * mm, topMargin=20 * mm, bottomMargin=18 * mm)
    story = [Paragraph(title, TITLE), Paragraph(subtitle, SUB)]
    for heading, blocks in sections:
        story.append(Paragraph(heading, H))
        for b in blocks:
            if isinstance(b, list):
                story.append(ListFlowable([ListItem(Paragraph(x, P), leftIndent=14) for x in b],
                                          bulletType="bullet", start="-", leftIndent=14))
                story.append(Spacer(1, 4))
            else:
                story.append(Paragraph(b, P))
    doc.build(story)
    print("wrote", filename)


SUBTITLE = "ShopSphere Retail Pvt. Ltd. | Effective 1 January 2026 | support@shopsphere.example"

build("Company-Overview-and-Contact.pdf", "About ShopSphere", SUBTITLE, [
    ("Who we are", [
        "ShopSphere is an online store based in Bengaluru, Karnataka, India. We sell electronics, fashion, home and kitchen products, "
        "sports and fitness gear, books, and beauty and personal care items. Every product is sourced from the brand or an authorised distributor, "
        "so you always receive 100 percent genuine products.",
        "Our registered office is Tower B, 4th Floor, Orchid Business Park, Whitefield, Bengaluru, Karnataka 560066. "
        "ShopSphere Retail Pvt. Ltd. is a fictional company created for demonstration purposes."]),
    ("How to contact customer support", [
        ["Email: support@shopsphere.example (we reply within 24 hours on working days).",
         "Toll-free phone: 1800-000-1234 (Monday to Saturday, 9:00 AM to 9:00 PM IST; Sunday, 10:00 AM to 6:00 PM IST).",
         "AI assistant: the chat bubble named Sphere on every page answers questions about orders, policies and products at any time of day.",
         "When you write to us, please include your order number so that we can help faster."]]),
    ("Our promises", [
        ["100 percent genuine products with a GST invoice for every order.",
         "Free standard delivery on orders of Rs. 999 and above.",
         "Easy 10-day returns on most products (see the Return and Refund Policy).",
         "Secure checkout and a clear privacy policy."]]),
    ("Business accounts and bulk orders", [
        "Companies, offices and schools can request bulk pricing for orders of 20 or more units of the same product. "
        "Email support@shopsphere.example with the subject line Bulk Order, the product names and the quantity needed. "
        "Our team replies with a quote within two working days."]),
])

build("Shipping-and-Delivery-Policy.pdf", "Shipping and Delivery Policy", SUBTITLE, [
    ("Delivery areas", [
        "We deliver to more than 19,000 PIN codes across India. We do not ship outside India at the moment. "
        "Enter your PIN code on the product page or at checkout to confirm that delivery is available."]),
    ("Shipping charges", [
        ["Orders with a cart value of Rs. 999 or more: standard delivery is free.",
         "Orders below Rs. 999: a flat standard shipping fee of Rs. 49 is added at checkout.",
         "There is no extra handling fee for Cash on Delivery orders."]]),
    ("Delivery time", [
        "Orders are packed and handed to our courier partner within 1 business day of being placed. "
        "Standard delivery usually takes 3 to 7 business days after dispatch. Metro cities such as Bengaluru, Mumbai, Delhi NCR, Chennai, "
        "Hyderabad, Kolkata and Pune are typically delivered in 2 to 4 business days. Remote areas and the North-East may take up to 9 business days.",
        "Business days are Monday to Saturday, excluding public holidays. Delivery times can be longer during big sale events, severe weather or strikes."]),
    ("Order status explained", [
        ["PLACED: we have received your order and it is being prepared.",
         "PACKED: your items are packed and waiting for the courier.",
         "SHIPPED: the order is with the courier and on its way to you.",
         "DELIVERED: the order has reached the delivery address.",
         "CANCELLED: the order was cancelled and any prepaid amount is being refunded."],
        "You can see the status of every order on the My Orders page after logging in. You will also receive an email when your order is shipped."]),
    ("Cash on Delivery", [
        "Cash on Delivery (COD) is available on orders up to Rs. 20,000. Please keep the exact amount ready. "
        "UPI payment to the delivery partner is accepted at the door where the courier supports it."]),
    ("Failed delivery and address changes", [
        "The courier will try to deliver up to 3 times. If delivery fails every time, the order returns to us and the amount is refunded after deducting "
        "the shipping fee for COD orders. To change the delivery address or phone number, email support@shopsphere.example before the order is shipped. "
        "Once an order is SHIPPED, the address can no longer be changed."]),
])

build("Return-and-Refund-Policy.pdf", "Return, Refund and Cancellation Policy", SUBTITLE, [
    ("Return window", [
        ["Most products (fashion, home and kitchen, sports and fitness, books): 10 days from the date of delivery.",
         "Electronics: 7 days from delivery, in the original packaging with all accessories, manuals and the invoice.",
         "Beauty and personal care: only unopened and unused items with intact seals can be returned. Opened or used products cannot be returned for hygiene reasons, "
         "unless they arrived damaged or are the wrong item.",
         "Books must be returned in unread, undamaged condition."]]),
    ("Reasons for return", [
        "You can return a product if it is damaged, defective, not as described, the wrong item, or if you simply changed your mind (change of mind returns apply only to unused products "
        "with tags and packaging intact). To start a return, email support@shopsphere.example with your order number, the product name and a photo if the item is damaged."]),
    ("Return pickup and fees", [
        "Return pickup from your address is free for damaged, defective, wrong or not-as-described items. For change-of-mind returns on orders below Rs. 999, "
        "a reverse pickup fee of Rs. 49 is deducted from the refund. Change-of-mind returns on orders of Rs. 999 or more are picked up free of charge."]),
    ("How refunds work", [
        ["After the courier picks up the item, our warehouse checks it within 2 business days.",
         "Prepaid orders (UPI, card): refunded to the original payment method within 5 to 7 business days after the quality check.",
         "Cash on Delivery orders: refunded by UPI or bank transfer within 5 to 7 business days. You will be asked to share your UPI ID or bank details by email.",
         "Original shipping charges are refunded only when the return is due to our mistake or a damaged or defective product."]]),
    ("Replacements", [
        "If a product is defective or damaged on arrival, you can choose a replacement instead of a refund, subject to stock availability. "
        "Replacements are shipped within 2 business days after the faulty item is picked up."]),
    ("Cancelling an order", [
        "You can cancel an order for free until it is shipped by emailing support@shopsphere.example with your order number. Prepaid amounts are refunded in 5 to 7 business days. "
        "Once the order is SHIPPED, please refuse the delivery or return the product after receiving it."]),
    ("Items that cannot be returned", [
        ["Products with broken seals, missing parts or signs of use (except for defects).",
         "Opened beauty, grooming and personal care items.",
         "Products damaged through misuse, accidents or unauthorised repair."]]),
])

build("Warranty-and-Repair-Policy.pdf", "Warranty and Repair Policy", SUBTITLE, [
    ("Warranty periods", [
        ["Electronics (earbuds, smartwatch, monitor, power bank): 12 months manufacturer warranty from the date of delivery.",
         "Chargers, cables and other accessories: 6 months.",
         "Home appliances (kettle, air purifier, trimmer): 12 months. Consumables such as HEPA filters are not covered.",
         "Footwear, bags and clothing: 3 months against manufacturing defects such as faulty stitching or sole separation.",
         "Cookware: 12 months against manufacturing defects. Damage from overheating or metal utensils is not covered."]]),
    ("How to claim warranty", [
        "Email support@shopsphere.example with your order number, a short description of the problem and a clear photo or video. "
        "Keep your GST invoice, which is emailed to you after dispatch and is also required for the claim. "
        "We will arrange pickup or share the nearest authorised service centre within 2 business days."]),
    ("Repair and replacement timeline", [
        "Repairs are normally completed within 7 to 10 business days after the item reaches the service centre. "
        "If a product cannot be repaired, we replace it with the same or an equivalent model within 15 days. "
        "If a replacement is not available, we refund the amount you paid."]),
    ("What the warranty does not cover", [
        ["Physical damage, cracks, bent parts or damage from drops.",
         "Liquid damage, unless the product is officially rated for water resistance (for example IPX4 earbuds can handle sweat and light splashes but not submersion).",
         "Damage from using the wrong charger, power surges or unauthorised repair.",
         "Normal wear and tear, scratches, and battery capacity loss after normal use."]]),
    ("Dead on arrival (DOA)", [
        "If an electronic product does not work when you open the box, report it within 7 days of delivery. We will replace it free of charge with priority dispatch, "
        "and pickup of the faulty item is free."]),
])

build("Payments-Pricing-and-Offers.pdf", "Payments, Pricing and Offers", SUBTITLE, [
    ("Accepted payment methods", [
        ["UPI (Google Pay, PhonePe, Paytm and any UPI app).",
         "Credit and debit cards (Visa, Mastercard, RuPay).",
         "Cash on Delivery (COD) for orders up to Rs. 20,000."],
        "Payments are processed over encrypted connections. ShopSphere never stores your full card number, CVV or UPI PIN."]),
    ("Prices and taxes", [
        "All prices on the website are in Indian Rupees (INR) and include GST. A GST invoice is emailed to you after your order is dispatched. "
        "The final amount payable is the cart value plus the shipping fee, if any. Orders of Rs. 999 and above ship free."]),
    ("Offers and sales", [
        "We run seasonal sale events such as the Republic Day Sale, the Summer Sale and the Festive Season Sale. Discounted prices are shown directly on the product page and "
        "applied automatically, so you do not need to enter anything at checkout. Coupon codes are not accepted at the moment. Sale prices apply to new orders only. "
        "We cannot adjust the price of an order that has already been placed."]),
    ("Price changes", [
        "Prices and stock can change without notice. The price you see when you place the order is the price you pay. "
        "If a product is listed at the wrong price because of an obvious error, we may cancel the order and refund you in full."]),
    ("Payment failures", [
        "If money is deducted but the order is not confirmed, the amount is automatically refunded to your account within 5 to 7 business days. "
        "If you do not receive it, email support@shopsphere.example with the transaction ID and a screenshot."]),
])

build("Frequently-Asked-Questions.pdf", "Frequently Asked Questions", SUBTITLE, [
    ("Account and orders", [
        "<b>How do I create an account?</b> Click Sign up in the top bar, enter your name, email and a password of at least 6 characters. You can browse without an account, but you need one to place an order.",
        "<b>How do I track my order?</b> Log in and open My Orders. Each order shows its status: PLACED, PACKED, SHIPPED, DELIVERED or CANCELLED. You can also ask the Sphere chatbot where your order is while you are logged in.",
        "<b>Can I order as a guest?</b> No. A free account is required so that you can see your order history and request returns.",
        "<b>What is the maximum quantity per order?</b> You can buy up to 10 units of the same product in one order.",
        "<b>I forgot my password.</b> Email support@shopsphere.example from your registered address and we will help you reset it."]),
    ("Products", [
        "<b>Are your products genuine?</b> Yes. We buy directly from brands and authorised distributors, and every product ships with a GST invoice and the manufacturer warranty.",
        "<b>How do I know if an item is in stock?</b> The product page shows the stock status. If a product is out of stock, you cannot add it to an order.",
        "<b>Can I get help choosing a product?</b> Yes. Ask the Sphere assistant, for example: suggest a gift under Rs. 2000, or which air purifier is good for a bedroom.",
        "<b>Do you sell used or refurbished items?</b> No. All products are brand new and sealed."]),
    ("Delivery and payment", [
        "<b>How long does delivery take?</b> Usually 3 to 7 business days, and 2 to 4 days in metro cities.",
        "<b>Is delivery free?</b> Yes, on orders of Rs. 999 and above. Below that, a Rs. 49 shipping fee applies.",
        "<b>Is Cash on Delivery available?</b> Yes, for orders up to Rs. 20,000 with no extra fee.",
        "<b>Do you deliver outside India?</b> Not yet."]),
    ("Returns and warranty", [
        "<b>What is your return policy?</b> Most products can be returned within 10 days of delivery, and electronics within 7 days. Opened beauty products cannot be returned.",
        "<b>When will I get my refund?</b> Within 5 to 7 business days after the returned item passes our quality check.",
        "<b>Is there a warranty?</b> Electronics and home appliances carry a 12-month manufacturer warranty. See the Warranty and Repair Policy for details.",
        "<b>Who do I contact for help?</b> Email support@shopsphere.example or call 1800-000-1234 during support hours."]),
])

build("Product-Care-and-Usage-Guide.pdf", "Product Care and Usage Guide", SUBTITLE, [
    ("Wireless earbuds and smartwatch", [
        ["Charge the earbuds case fully before first use. A full charge gives roughly 30 hours of total playback with the case.",
         "Wipe earbuds with a dry, soft cloth after workouts. IPX4 means sweat and light splashes are fine, but do not wear them in the shower or swimming pool.",
         "Smartwatch: charge it with the supplied magnetic charger only. Battery life is up to 7 days with normal use and about 2 days with GPS and always-on display.",
         "Keep Bluetooth devices updated through the companion app for best performance."]]),
    ("Chargers and power banks", [
        ["Use a certified USB-C cable rated for at least 65W with the VoltCharge GaN charger to get full speed.",
         "Power banks are airline safe up to 20000mAh. Carry them in your hand luggage, never in checked luggage.",
         "Recharge a power bank at least once every 3 months if you are not using it, to keep the battery healthy."]]),
    ("Air purifier", [
        ["Place the AirPure HEPA purifier at least 30 cm away from walls so that air can flow freely.",
         "Replace the HEPA filter every 6 to 8 months, or sooner when the filter indicator turns red. Heavy pollution or pets can shorten filter life.",
         "Clean the pre-filter with a vacuum cleaner every 2 to 4 weeks.",
         "Use night mode while sleeping for near-silent operation."]]),
    ("Kitchen products", [
        ["Electric kettle: descale every month by boiling a mix of water and a spoon of citric acid or white vinegar, then rinse well. Never switch on an empty kettle.",
         "Non-stick cookware: cook on low to medium heat and use wooden or silicone spatulas. Hand wash with a soft sponge to make the coating last longer.",
         "Memory foam pillows: air them in a shaded place every few weeks. Remove and machine wash the cover on a gentle cycle; do not wash the foam itself."]]),
    ("Fitness gear", [
        ["Yoga mat: wipe with a damp cloth and mild soap, then air dry away from direct sunlight. Do not machine wash.",
         "Adjustable dumbbells: always make sure the dial is fully locked before lifting. Start with lighter weights and increase gradually. Store them on a flat surface."]]),
    ("Beauty and personal care", [
        ["Vitamin C serum: do a patch test on your inner arm 24 hours before first use. Apply 3 to 4 drops on clean skin in the morning and always follow with sunscreen. "
         "Store in a cool, dark place and close the cap tightly because vitamin C loses strength with air and light.",
         "Electric trimmer: brush off hair after every use, rinse the washable head under running water, dry it fully and apply a drop of oil on the blades once a month."]]),
])

build("Privacy-and-Terms-Summary.pdf", "Privacy Policy and Terms of Use (Summary)", SUBTITLE, [
    ("What data we collect", [
        "When you create an account we store your name, email address and a securely hashed password. When you place an order we also store your delivery name, address, phone number "
        "and the items you bought. If you chat with the Sphere assistant, your messages are processed to answer your question."]),
    ("How we use your data", [
        ["To process and deliver your orders and to send order updates.",
         "To provide customer support and handle returns, refunds and warranty claims.",
         "To improve our website and our AI assistant.",
         "We never sell your personal information."]]),
    ("AI assistant and your privacy", [
        "The Sphere assistant uses a third-party AI service to generate answers. Please do not share card numbers, passwords or UPI PINs in the chat. "
        "When you are logged in, the assistant can see your recent orders so that it can answer questions about them; it cannot see other customers' data."]),
    ("Your rights", [
        "You can ask us at any time to access, correct or delete your personal data by emailing support@shopsphere.example. "
        "We keep order and invoice records for as long as the law requires, and delete other data within 30 days of an account deletion request."]),
    ("Terms of use", [
        ["You must be 18 or older to place an order, or use the site under the supervision of a parent or guardian.",
         "Keep your login details private. You are responsible for activity on your account.",
         "Product images and descriptions are as accurate as possible, but colours may look slightly different on different screens.",
         "ShopSphere can cancel orders in case of suspected fraud, pricing errors or stock problems, and will refund any amount paid.",
         "These terms are governed by the laws of India. Disputes fall under the jurisdiction of the courts in Bengaluru."]]),
])
