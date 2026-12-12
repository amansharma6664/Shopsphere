package com.shopsphere.ai;

import com.shopsphere.order.OrderDtos.OrderDto;
import com.shopsphere.order.OrderService;
import com.shopsphere.product.Product;
import com.shopsphere.product.ProductRepository;
import com.shopsphere.security.AuthUser;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * The shopping assistant (RAG). For every message it:
 *  1. embeds the question and retrieves the best document chunks and catalogue products (vector search),
 *  2. adds the logged-in customer's recent orders,
 *  3. asks the LLM to answer from that context only.
 * Without an LLM (no key / no credit) it still answers: greetings, order status, product suggestions
 * (with budget filtering) and short answers extracted from the documents.
 */
@Service
public class ChatService {
    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private static final String SYSTEM_PROMPT = """
            You are "Sphere", the friendly shopping assistant of ShopSphere, an online store in India.
            Rules:
            - Use ONLY the context below for company policies, product details, prices, stock and order information.
            - If the answer is not in the context, say you are not sure and suggest emailing support@shopsphere.example.
            - Never invent discounts, coupon codes, delivery dates, prices or policies.
            - Keep answers short and friendly (about 120 words at most). Use Rs. or the rupee sign for prices.
            - When recommending products, only recommend products listed in the context and mention their exact names.
            - If the customer asks about their order and no order data is in the context, ask them to log in first.
            - Reply in the same language the customer writes in (English, Hindi or Hinglish).
            """;

    private static final Pattern GREETING = Pattern.compile("(?i)^\\s*(hi+|hello+|hey+|hola|namaste|namaskar|good (morning|afternoon|evening))\\b[\\s!.?]*$");
    private static final Pattern THANKS = Pattern.compile("(?i)\\b(thanks|thank you|thx|shukriya|dhanyavaad|dhanyavad)\\b");
    private static final Pattern ORDER_INTENT = Pattern.compile("(?i)\\b(my orders?|track(ing)?|where is my|order status|mera order|meri order)\\b");
    private static final Pattern WANTS_PRODUCTS = Pattern.compile("(?i)\\b(suggest|recommend|gift|best|buy|looking for|show me|under|below|cheap|budget|which|need a|want a)\\b");
    private static final Pattern WANTS_DOCS = Pattern.compile("(?i)\\b(return|refund|policy|warranty|shipping|delivery|deliver|cancel|payment|cod|cash on delivery|replace|exchange|contact|support|hours|invoice|gst)\\b");
    private static final Pattern BUDGET = Pattern.compile("(?i)(?:under|below|less than|upto|up to|within|max(?:imum)?|budget(?: of)?)\\s*(?:rs\\.?|inr|\u20B9)?\\s*([0-9][0-9,]*)");
    private static final Pattern HEADING_MARK = Pattern.compile("\u27E6([^\u27E7]*)\u27E7");

    public record Turn(String role, String content) {}

    public record ProductCard(Long id, String name, BigDecimal price, String category, int stock) {}

    public record ChatResponse(String answer, List<ProductCard> products, List<String> sources, boolean aiPowered) {}

    private record Fallback(String text, boolean fromDocs, boolean showProducts) {}

    private final VectorStore store;
    private final EmbeddingService embeddings;
    private final OpenAiClient openAi;
    private final ProductRepository products;
    private final OrderService orders;

    public ChatService(VectorStore store, EmbeddingService embeddings, OpenAiClient openAi,
                       ProductRepository products, OrderService orders) {
        this.store = store;
        this.embeddings = embeddings;
        this.openAi = openAi;
        this.products = products;
        this.orders = orders;
    }

    public ChatResponse chat(String rawMessage, List<Turn> history, AuthUser user) {
        String message = rawMessage.trim();
        if (message.length() > 1000) {
            message = message.substring(0, 1000);
        }

        List<VectorStore.Hit> docHits;
        List<VectorStore.Hit> productHits;
        try {
            float[] queryVector = embeddings.embed(message);
            double min = embeddings.minScore();
            docHits = store.search(queryVector, KnowledgeChunk.SourceType.DOCUMENT, 4, min);
            productHits = store.search(queryVector, KnowledgeChunk.SourceType.PRODUCT, 5, min);
        } catch (Exception e) {
            log.warn("Retrieval failed: {}", e.toString());
            return new ChatResponse(
                    "I'm having trouble reaching my AI service right now. Please try again in a moment, "
                            + "or email support@shopsphere.example.",
                    List.of(), List.of(), false);
        }

        List<Product> matched = loadMatched(productHits);
        BigDecimal budget = extractBudget(message);
        if (budget != null) {
            matched = applyBudget(matched, budget);
        }

        boolean wantsProducts = WANTS_PRODUCTS.matcher(message).find() || budget != null;
        boolean wantsDocs = WANTS_DOCS.matcher(message).find();
        boolean cardsByScore = !productHits.isEmpty()
                && (docHits.isEmpty() || productHits.get(0).score() >= docHits.get(0).score());
        boolean showCards = !matched.isEmpty() && (wantsProducts || (!wantsDocs && cardsByScore));

        String answer = null;
        boolean aiPowered = false;
        if (openAi.isConfigured() && embeddings.usingOpenAi()) {
            List<Map<String, String>> messages = new ArrayList<>();
            messages.add(Map.of("role", "system", "content", SYSTEM_PROMPT + "\n--- CONTEXT ---\n" + buildContext(docHits, matched, user)));
            if (history != null) {
                int from = Math.max(0, history.size() - 8);
                for (Turn t : history.subList(from, history.size())) {
                    if (t == null || t.content() == null || t.role() == null) {
                        continue;
                    }
                    if (t.role().equals("user") || t.role().equals("assistant")) {
                        String c = t.content().length() > 1200 ? t.content().substring(0, 1200) : t.content();
                        messages.add(Map.of("role", t.role(), "content", c));
                    }
                }
            }
            messages.add(Map.of("role", "user", "content", message));
            try {
                answer = openAi.chat(messages);
                aiPowered = answer != null && !answer.isBlank();
            } catch (Exception e) {
                log.warn("LLM call failed, using the built-in answerer: {}", e.toString());
            }
        }

        boolean fromDocs = aiPowered;
        if (!aiPowered) {
            Fallback fb = fallbackAnswer(message, user, docHits, matched, showCards, budget);
            answer = fb.text();
            showCards = fb.showProducts();
            fromDocs = fb.fromDocs();
        }

        List<ProductCard> cards = showCards
                ? matched.stream().limit(3)
                        .map(p -> new ProductCard(p.getId(), p.getName(), p.getPrice(), p.getCategory(), p.getStock()))
                        .toList()
                : List.of();

        Set<String> sources = new LinkedHashSet<>();
        if (fromDocs && cards.isEmpty()) {
            for (VectorStore.Hit h : docHits) {
                sources.add(KnowledgeService.prettyName(h.entry().sourceName()));
            }
        }
        List<String> sourceList = new ArrayList<>(sources);
        if (!aiPowered && sourceList.size() > 1) {
            sourceList = sourceList.subList(0, 1); // the extracted answer comes mainly from the best document
        }
        return new ChatResponse(answer, cards, sourceList, aiPowered);
    }

    // ------------------------------------------------------------------ retrieval helpers

    private List<Product> loadMatched(List<VectorStore.Hit> productHits) {
        List<Long> ids = productHits.stream().map(h -> h.entry().refId()).toList();
        Map<Long, Product> byId = products.findAllById(ids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        return ids.stream().map(byId::get).filter(Objects::nonNull).collect(Collectors.toCollection(ArrayList::new));
    }

    private static BigDecimal extractBudget(String message) {
        Matcher m = BUDGET.matcher(message);
        if (m.find()) {
            try {
                return new BigDecimal(m.group(1).replace(",", ""));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    /** Keeps only in-budget, in-stock products; for generic requests ("a gift under 2000") fills with top-rated ones. */
    private List<Product> applyBudget(List<Product> matched, BigDecimal budget) {
        List<Product> within = matched.stream()
                .filter(p -> p.getStock() > 0 && p.getPrice().compareTo(budget) <= 0)
                .collect(Collectors.toCollection(ArrayList::new));
        if (matched.isEmpty()) {
            products.findAll().stream()
                    .filter(p -> p.getStock() > 0 && p.getPrice().compareTo(budget) <= 0)
                    .sorted((a, b) -> Double.compare(b.getRating(), a.getRating()))
                    .limit(5)
                    .forEach(within::add);
        }
        return within.size() > 5 ? new ArrayList<>(within.subList(0, 5)) : within;
    }

    private String buildContext(List<VectorStore.Hit> docHits, List<Product> matched, AuthUser user) {
        StringBuilder ctx = new StringBuilder();
        ctx.append("### Company knowledge (policies, FAQ, guides)\n");
        if (docHits.isEmpty()) {
            ctx.append("(no matching company document found)\n");
        }
        for (int i = 0; i < docHits.size(); i++) {
            String text = HEADING_MARK.matcher(docHits.get(i).entry().content()).replaceAll("$1:");
            ctx.append("[").append(i + 1).append("] ").append(text).append("\n\n");
        }

        ctx.append("### Products from the live catalogue\n");
        if (matched.isEmpty()) {
            ctx.append("(no matching product found)\n");
        }
        for (Product p : matched) {
            ctx.append("- ").append(p.getName())
                    .append(" | category: ").append(p.getCategory())
                    .append(" | price: Rs. ").append(p.getPrice().stripTrailingZeros().toPlainString())
                    .append(" | ").append(p.getStock() > 0 ? "in stock (" + p.getStock() + " left)" : "out of stock")
                    .append(" | rating: ").append(p.getRating())
                    .append(" | ").append(p.getDescription())
                    .append("\n");
        }

        if (user != null) {
            ctx.append("\n### The logged-in customer's recent orders\n");
            List<OrderDto> recent = orders.recentForUser(user.id(), 5);
            if (recent.isEmpty()) {
                ctx.append("(this customer has no orders yet)\n");
            }
            for (OrderDto o : recent) {
                String items = o.items().stream().map(i -> i.name() + " x" + i.quantity()).collect(Collectors.joining(", "));
                ctx.append("- Order #").append(o.id())
                        .append(" | status: ").append(o.status())
                        .append(" | placed: ").append(o.createdAt().toString(), 0, 10)
                        .append(" | total: Rs. ").append(o.total().stripTrailingZeros().toPlainString())
                        .append(" | payment: ").append(o.paymentMethod())
                        .append(" | items: ").append(items)
                        .append("\n");
            }
        }
        return ctx.toString();
    }

    // ------------------------------------------------------------------ answers without an LLM

    private Fallback fallbackAnswer(String message, AuthUser user, List<VectorStore.Hit> docHits,
                                    List<Product> matched, boolean showCards, BigDecimal budget) {
        if (GREETING.matcher(message).matches()) {
            return new Fallback("Hi! I'm Sphere, ShopSphere's assistant. Ask me about products, delivery, returns, warranty or your orders.", false, false);
        }
        if (message.length() < 40 && THANKS.matcher(message).find()) {
            return new Fallback("You're welcome! Is there anything else I can help you with?", false, false);
        }
        if (ORDER_INTENT.matcher(message).find()) {
            return new Fallback(orderSummary(user), false, false);
        }
        if (showCards) {
            return new Fallback(productList(matched, budget), false, true);
        }
        if (budget != null && matched.isEmpty()) {
            return new Fallback("I couldn't find in-stock products under " + rupees(budget)
                    + " for that. Try a higher budget or browse by category.", false, false);
        }
        String extracted = docHits.isEmpty() ? null : ExtractiveAnswerer.answer(message, docHits);
        if (extracted != null && !extracted.isBlank()) {
            return new Fallback(extracted, true, false);
        }
        if (!matched.isEmpty()) {
            return new Fallback(productList(matched, null), false, true);
        }
        return new Fallback("I couldn't find anything about that. Try rephrasing, or email support@shopsphere.example "
                + "and our team will help you.", false, false);
    }

    private String productList(List<Product> matched, BigDecimal budget) {
        StringBuilder sb = new StringBuilder("Here are some options");
        if (budget != null) {
            sb.append(" under ").append(rupees(budget));
        }
        sb.append(" you might like:");
        for (Product p : matched.stream().limit(3).toList()) {
            sb.append("\n\u2022 ").append(p.getName()).append(" \u2013 ").append(rupees(p.getPrice()));
            if (p.getStock() <= 0) {
                sb.append(" (out of stock)");
            }
        }
        sb.append("\nTap a product below to see the details.");
        return sb.toString();
    }

    private String orderSummary(AuthUser user) {
        if (user == null) {
            return "Please log in first so I can look up your orders. After logging in, ask me again or open the My orders page.";
        }
        List<OrderDto> recent = orders.recentForUser(user.id(), 3);
        if (recent.isEmpty()) {
            return "You haven't placed any orders yet. Once you do, I can tell you its status here.";
        }
        OrderDto o = recent.get(0);
        String items = o.items().stream().map(i -> i.name() + " x" + i.quantity()).collect(Collectors.joining(", "));
        StringBuilder sb = new StringBuilder();
        sb.append("Your latest order is #").append(o.id()).append(" (").append(items).append(").\n");
        sb.append("Status: ").append(o.status()).append(" - ").append(statusMeaning(o.status())).append("\n");
        sb.append("Placed on ").append(o.createdAt().toString(), 0, 10).append(", total ").append(rupees(o.total()))
                .append(", paid by ").append(o.paymentMethod()).append(".");
        if (recent.size() > 1) {
            sb.append("\nYou can see your other orders on the My orders page.");
        }
        return sb.toString();
    }

    private static String statusMeaning(String status) {
        return switch (status) {
            case "PLACED" -> "we've received it and are preparing it for dispatch.";
            case "PACKED" -> "it's packed and waiting for the courier.";
            case "SHIPPED" -> "it's on its way to you (usually 3 to 7 business days after dispatch).";
            case "DELIVERED" -> "it has been delivered.";
            case "CANCELLED" -> "it was cancelled and any prepaid amount is being refunded.";
            default -> "see the My orders page for details.";
        };
    }

    private static String rupees(BigDecimal amount) {
        return "\u20B9" + String.format(Locale.US, "%,d", amount.longValue());
    }
}
