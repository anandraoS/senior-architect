package com.senior.parcelpath.mvc.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.senior.parcelpath.core.service.TrackingService;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Shared beans: the clock, the in-memory tracking service (bean name {@code trackingService}, tests call {@code reset()} on it)
 * and the one JSON mapper used for every JSON text this runtime writes or parses.
 */
@Configuration(proxyBeanMethods = false)
public class ServiceBeans {

    /** UTC system clock handed to the tracking service. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    /** The in-memory tracking service; constructing it seeds the 100-parcel fixture. */
    @Bean(name = "trackingService")
    public TrackingService trackingService(Clock clock) {
        return new TrackingService(clock);
    }

    /**
     * Strict, shared mapper (Jackson 3 mappers are immutable and thread safe).
     * <ul>
     *   <li>unknown properties and trailing tokens are rejected, duplicate keys are a syntax error (strict request reader, ADR-012);</li>
     *   <li>property order is the record component order (alphabetical sorting is switched off explicitly, so the JSON
     *       shape of the contract does not depend on a Jackson default);</li>
     *   <li>timestamps are Strings in every DTO, so no time module is needed.</li>
     * </ul>
     * Because this bean exists, Boot's own mapper auto-configuration backs off and this mapper also writes the REST responses.
     */
    @Bean
    public JsonMapper parcelPathJsonMapper() {
        return JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .build();
    }
}
