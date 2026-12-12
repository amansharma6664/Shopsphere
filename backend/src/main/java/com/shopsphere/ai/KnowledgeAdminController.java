package com.shopsphere.ai;

import com.shopsphere.common.ApiException;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Admin-only: manage the PDFs the chatbot learns from. */
@RestController
@RequestMapping("/api/admin/knowledge")
public class KnowledgeAdminController {
    private final KnowledgeService knowledge;
    private final VectorStore store;

    public KnowledgeAdminController(KnowledgeService knowledge, VectorStore store) {
        this.knowledge = knowledge;
        this.store = store;
    }

    @GetMapping
    public List<KnowledgeService.DocInfo> list() {
        return knowledge.listDocuments();
    }

    @PostMapping
    public Map<String, Object> upload(@RequestParam("file") MultipartFile file) throws IOException {
        String original = file.getOriginalFilename() == null ? "document.pdf" : file.getOriginalFilename();
        String name = original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).replaceAll("[^A-Za-z0-9._ -]", "_");
        if (name.length() > 200) {
            name = name.substring(name.length() - 200);
        }
        if (!name.toLowerCase().endsWith(".pdf")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only PDF files are supported");
        }
        if (file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "The file is empty");
        }
        int chunks = knowledge.ingestPdf(name, file.getBytes());
        store.reload();
        return Map.of("name", name, "chunks", chunks);
    }

    @DeleteMapping("/{name}")
    public Map<String, Object> delete(@PathVariable String name) {
        knowledge.deleteDocument(name);
        store.reload();
        return Map.of("deleted", name);
    }
}
