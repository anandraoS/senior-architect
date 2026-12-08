package com.senior.pocketbank.adapter.in.web;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Factory of the single strict mapper of the web adapter (Jackson 3 mappers are immutable and thread safe).
 * <ul>
 *   <li>duplicate property names are a syntax error and trailing tokens are rejected when reading;</li>
 *   <li>alphabetical property sorting is switched off explicitly (Jackson 3 sorts by default), so records keep their
 *       component order, which is the field order of the contract;</li>
 *   <li>timestamps are Strings in every model, so no time module is needed.</li>
 * </ul>
 */
public final class StrictJsonMapper {

    private StrictJsonMapper() {
    }

    /**
     * Builds the mapper.
     *
     * @return a new strict mapper
     */
    public static JsonMapper create() {
        return JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .build();
    }
}
