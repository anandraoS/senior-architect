package com.senior.booknest.api;

import java.util.regex.Pattern;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.senior.booknest.recommend.Recommendation;
import com.senior.booknest.recommend.RecommendationService;

/** Personalised recommendations. */
@RestController
public class RecommendationController {

    private static final Pattern SESSION = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    private final RecommendationService service;

    public RecommendationController(RecommendationService service) {
        this.service = service;
    }

    /**
     * @param customerId customer id (1..100 in the default fixture)
     * @param limit      1..50, default 10
     * @param session    opaque client session label, 1-64 characters of [A-Za-z0-9_-]; part of the cache key
     */
    @GetMapping("/recommendations")
    public Recommendation recommendations(
            @RequestParam(name = "customerId") long customerId,
            @RequestParam(name = "limit", defaultValue = "10") int limit,
            @RequestParam(name = "session", defaultValue = "default") String session) {
        if (limit < 1 || limit > RecommendationService.MAX_LIMIT) {
            throw new ApiException(400, "invalid_parameter", "limit must be 1.." + RecommendationService.MAX_LIMIT);
        }
        if (!SESSION.matcher(session).matches()) {
            throw new ApiException(400, "invalid_parameter", "session must match [A-Za-z0-9_-]{1,64}");
        }
        return service.recommend(customerId, limit, session);
    }
}
