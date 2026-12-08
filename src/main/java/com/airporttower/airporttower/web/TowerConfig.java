package com.airporttower.airporttower.web;

import com.airporttower.airporttower.engine.RouteService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Creates the plain engine objects as beans so the engine classes themselves stay free of Spring. */
@Configuration
public class TowerConfig {

    @Bean
    public RouteService routeService() {
        return new RouteService();
    }
}
