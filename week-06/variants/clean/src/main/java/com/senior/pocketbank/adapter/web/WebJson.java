package com.senior.pocketbank.adapter.web;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Interface adapter (web): the single factory of the web layer's strict JSON mapper (Jackson 3, immutable and thread safe).
 * <ul>
 *   <li>Property order is the record component order: Jackson 3 sorts alphabetically by default, so that is switched off
 *       explicitly; the contract fixes the field order.</li>
 *   <li>Duplicate property names and trailing tokens are syntax errors when a request body is read.</li>
 *   <li>Every timestamp in a view is a String, so no time module is needed.</li>
 * </ul>
 * The wiring in the framework ring registers the result as a bean; the tests call this factory directly.
 */
public final class WebJson {

    private WebJson() {
    }

    /**
     * Builds the mapper.
     *
     * @return a new strict mapper
     */
    public static JsonMapper newMapper() {
        return JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .build();
    }
}
