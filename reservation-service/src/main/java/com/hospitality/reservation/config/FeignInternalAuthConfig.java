package com.hospitality.reservation.config;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Lets service-to-service calls pass the downstream InternalAuthFilter. */
@Configuration
public class FeignInternalAuthConfig {

    @Bean
    public RequestInterceptor internalTokenInterceptor(@Value("${security.internal.token}") String token) {
        return template -> template.header(InternalAuthFilter.HEADER, token);
    }
}
