package com.shopsphere.product;

import com.shopsphere.ai.EmbeddingService;
import com.shopsphere.ai.KnowledgeChunk;
import com.shopsphere.ai.VectorStore;
import com.shopsphere.common.ApiException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ProductController {
    private static final Logger log = LoggerFactory.getLogger(ProductController.class);

    private final ProductRepository products;
    private final VectorStore vectorStore;
    private final EmbeddingService embeddings;

    public ProductController(ProductRepository products, VectorStore vectorStore, EmbeddingService embeddings) {
        this.products = products;
        this.vectorStore = vectorStore;
        this.embeddings = embeddings;
    }

    @GetMapping("/products")
    public List<Product> list(@RequestParam(defaultValue = "") String category,
                              @RequestParam(defaultValue = "") String q) {
        return products.search(category.trim(), q.trim());
    }

    @GetMapping("/products/{id}")
    public Product get(@PathVariable Long id) {
        return products.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    @GetMapping("/categories")
    public List<String> categories() {
        return products.findCategories();
    }

    /** AI "smart search": finds products by meaning, not just by keywords. */
    @GetMapping("/products/search")
    public List<Product> semanticSearch(@RequestParam String q) {
        String query = q.trim();
        if (query.isEmpty()) {
            return List.of();
        }
        try {
            List<VectorStore.Hit> hits = vectorStore.searchText(query, KnowledgeChunk.SourceType.PRODUCT, 8, embeddings.minScore());
            List<Long> ids = new ArrayList<>();
            for (VectorStore.Hit h : hits) {
                ids.add(h.entry().refId());
            }
            Map<Long, Product> byId = products.findAllById(ids).stream()
                    .collect(Collectors.toMap(Product::getId, Function.identity()));
            List<Product> ordered = new ArrayList<>();
            for (Long id : ids) {
                Product p = byId.get(id);
                if (p != null) {
                    ordered.add(p);
                }
            }
            return ordered;
        } catch (Exception e) {
            log.warn("Semantic search failed, falling back to keyword search: {}", e.toString());
            return products.search("", query);
        }
    }
}
