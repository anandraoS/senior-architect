package com.senior.pocketbank.infrastructure.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Infrastructure (web adapter): the strict JSON mapper shared by the controllers, the error handler and the body reader.
 * It lives in the web adapter (not in the configuration adapter) because only the web adapter uses it, and adapters must not
 * depend on each other. Because this bean exists, Boot's own mapper auto-configuration backs off.
 */
@Configuration(proxyBeanMethods = false)
public class WebMapperConfig {

    /**
     * The mapper bean.
     *
     * @return the strict mapper
     */
    @Bean
    public JsonMapper pocketBankJsonMapper() {
        return create();
    }

    /**
     * Builds the strict mapper (Jackson 3 mappers are immutable and thread safe):
     * <ul>
     *   <li>duplicate property names and trailing tokens are errors, unknown properties are errors;</li>
     *   <li>property order is the record component order: alphabetical sorting is switched off explicitly, so the JSON
     *       shape of the contract does not depend on a Jackson default;</li>
     *   <li>timestamps are Strings in every DTO, so no time module is needed.</li>
     * </ul>
     *
     * @return a new mapper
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
