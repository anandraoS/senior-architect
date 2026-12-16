package com.senior.parcelpath.mvc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * ParcelPath tracking service on Spring MVC: REST on 20401, gRPC on 20402 and an optional local TLS connector on 20403, all
 * bound to 127.0.0.1. Whether Tomcat uses platform or virtual threads is decided by
 * {@code spring.threads.virtual.enabled} (the runtime modes {@code mvc-platform} and {@code mvc-virtual}). Every parcel, courier
 * and city is fictional. GENERATED / NOT EXECUTED.
 */
@org.springframework.context.annotation.Import({lab.events.BusinessEvents.class, lab.events.BusinessEventAdvice.class})
@SpringBootApplication
@ConfigurationPropertiesScan
public class ParcelPathMvcApplication {

    /**
     * Starts the application.
     *
     * @param args command line arguments (properties such as {@code --parcelpath.lab.enabled=true})
     */
    public static void main(String[] args) {
        SpringApplication.run(ParcelPathMvcApplication.class, args);
    }
}
