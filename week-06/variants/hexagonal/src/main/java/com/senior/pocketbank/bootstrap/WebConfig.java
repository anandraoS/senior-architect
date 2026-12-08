package com.senior.pocketbank.bootstrap;

import com.senior.pocketbank.adapter.in.web.StrictJsonMapper;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import tools.jackson.databind.json.JsonMapper;

/**
 * Composition-root wiring for the driving web adapter: the single strict mapper. Because this bean exists, Boot's own
 * mapper auto-configuration backs off, so the response field order and the strict reading do not depend on a framework
 * default.
 */
@Configuration(proxyBeanMethods = false)
public class WebConfig {

    /**
     * The strict web mapper.
     *
     * @return the mapper built by {@link StrictJsonMapper}
     */
    @Bean
    public JsonMapper pocketBankJsonMapper() {
        return StrictJsonMapper.create();
    }
}
