package com.senior.booknest.admin;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.senior.booknest.api.ApiException;
import com.senior.booknest.cache.RecommendationCache;
import com.senior.booknest.catalog.CatalogStore;
import com.senior.booknest.catalog.ImportReport;

import jakarta.servlet.http.HttpServletRequest;

/** Token-protected administration: catalogue CSV import and cache reset. */
@RestController
public class AdminController {

    /** Maximum accepted request body: 5 MiB. */
    static final int MAX_BODY_BYTES = 5 * 1024 * 1024;

    private static final Logger LOG = Logger.getLogger(AdminController.class.getName());

    private final AdminAuth auth;
    private final CatalogStore store;
    private final RecommendationCache cache;

    public AdminController(AdminAuth auth, CatalogStore store, RecommendationCache cache) {
        this.auth = auth;
        this.store = store;
        this.cache = cache;
    }

    /**
     * Imports books from CSV. The body must be {@code text/csv} (parameters such as charset are allowed), at most
     * 5 MiB, with the header exactly {@code sku,title,author,genre,year,priceMinor,ratingTenths}. Rows whose SKU
     * already exists are rejected, which makes re-sending the same file harmless.
     */
    @PostMapping("/admin/import")
    public ImportReport importCsv(
            @RequestHeader(name = "X-Admin-Token", required = false) String token,
            HttpServletRequest request) throws IOException {
        auth.require(token);
        String contentType = request.getContentType();
        String mediaType = contentType == null ? "" : contentType.toLowerCase(Locale.ROOT).split(";", 2)[0].trim();
        if (!mediaType.equals("text/csv")) {
            throw new ApiException(415, "unsupported_media_type", "Content-Type must be text/csv");
        }
        byte[] body = request.getInputStream().readNBytes(MAX_BODY_BYTES + 1);
        if (body.length > MAX_BODY_BYTES) {
            throw new ApiException(413, "payload_too_large", "body exceeds " + MAX_BODY_BYTES + " bytes");
        }
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(body)).toString();
        } catch (CharacterCodingException e) {
            throw new ApiException(400, "invalid_csv", "body is not valid UTF-8");
        }
        try {
            ImportReport report = store.importCsv(text);
            LOG.info("admin import: bytes=" + body.length + " report=" + report);
            return report;
        } catch (IllegalArgumentException e) {
            throw new ApiException(400, "invalid_csv", e.getMessage());
        }
    }

    /** Empties the recommendation cache (scenarios use it to start from a known state). */
    @PostMapping("/admin/cache/clear")
    public Map<String, String> clearCache(
            @RequestHeader(name = "X-Admin-Token", required = false) String token) {
        auth.require(token);
        cache.clear();
        LOG.info("admin cache clear");
        return Map.of("status", "cleared");
    }
}
