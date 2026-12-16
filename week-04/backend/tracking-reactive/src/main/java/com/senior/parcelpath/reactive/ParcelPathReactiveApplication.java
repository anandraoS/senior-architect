package com.senior.parcelpath.reactive;

import java.time.Clock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Bean;

import com.senior.parcelpath.core.service.TrackingService;

import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * ParcelPath on Spring WebFlux (port 20404): the comparison runtime of Week 04. Same REST contract as tracking-mvc, no gRPC and
 * no TLS (known defect 4). The courier ETA call is a genuinely nonblocking dependency (WebClient), so a slow courier holds a
 * subscription, not a thread. GENERATED / NOT EXECUTED.
 */
@org.springframework.context.annotation.Import({lab.events.BusinessEvents.class})
@SpringBootApplication
@ConfigurationPropertiesScan
public class ParcelPathReactiveApplication {

    public static void main(String[] args) {
        SpringApplication.run(ParcelPathReactiveApplication.class, args);
    }

    /** UTC clock of the in-memory tracking service. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    /**
     * The shared core service, bean name {@code trackingService} (tests call {@code reset()} on it). It is CPU-only and in
     * memory, so the handlers call it directly on the event loop.
     */
    @Bean
    TrackingService trackingService(Clock clock) {
        return new TrackingService(clock);
    }

    /**
     * The one JSON mapper: writes every response body and parses request bodies and courier answers strictly (unknown
     * properties, trailing tokens and duplicate keys fail), independent of Spring's codec configuration (check C-03). The
     * settings are the same as in tracking-mvc: Jackson 3 sorts properties alphabetically by default, which is switched
     * off so that the JSON property order stays the record component order of the contract.
     */
    @Bean
    JsonMapper jsonMapper() {
        return JsonMapper.builder()
                .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
                .disable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                .build();
    }
}
