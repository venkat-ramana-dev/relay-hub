package dev.venkat.relayhub.dto.internal;

public record ProcessNotificationDto(
        Long id,
        String targetUrl,
        String payload
) {}
