package com.yourcompany.kyc.document.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import in.zeta.oms.atropos.client.AtroposPublisherClient;

@Configuration
public class AtroposPublisherConfig {

    @Bean
    public AtroposPublisherClient atroposPublisherClient() {
        return new AtroposPublisherClient();
    }

}