package com.example;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

class SpringModulithArchitectureTest {

    @Test
    void verifiesApplicationModuleBoundaries() {
        ApplicationModules.of(WebAppApplication.class).verify();
    }
}
