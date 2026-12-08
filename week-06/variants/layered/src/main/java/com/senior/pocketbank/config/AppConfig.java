package com.senior.pocketbank.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Shared infrastructure beans (architectural role: wiring in the config package). The layers are wired by component
 * scanning; only the clock and the single strict JSON mapper need an explicit definition.
 */
@Configuration(proxyBeanMethods = false)
public class AppConfig {

    /** UTC system clock handed to the transfer service. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /**
     * The single web-layer mapper. Because this bean exists, Boot's own mapper auto-configuration backs off.
     *
     * @return the strict mapper, see {@link #newStrictMapper()}
     */
    @Bean
    public JsonMapper pocketBankJsonMapper() {
        return newStrictMapper();
    }

    /**
     * Builds the strict mapper (Jackson 3 mappers are immutable and thread safe):
     * <ul>
     *   <li>duplicate properties are a syntax error and trailing tokens are refused (strict request reading);</li>
     *   <li>unknown properties are refused when binding;</li>
     *   <li>alphabetical property sorting is OFF, so response fields keep the record component order that the contract
     *       fixes (Jackson 3 sorts alphabetically by default);</li>
     *   <li>timestamps are Strings in every response record, so no time module is needed.</li>
     * </ul>
     *
     * @return a new mapper (a static factory so that plain tests can build the same mapper without Spring)
     */
    public static JsonMapper newStrictMapper() {
        return JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .build();
    }
}
