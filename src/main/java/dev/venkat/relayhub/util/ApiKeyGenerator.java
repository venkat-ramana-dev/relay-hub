package dev.venkat.relayhub.util;

import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ApiKeyGenerator {

    public String generate() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
