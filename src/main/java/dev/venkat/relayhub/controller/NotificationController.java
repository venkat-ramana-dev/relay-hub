package dev.venkat.relayhub.controller;

import dev.venkat.relayhub.dto.request.ScheduleNotificationRequest;
import dev.venkat.relayhub.dto.response.NotificationResponse;
import dev.venkat.relayhub.entity.UserPrincipal;
import dev.venkat.relayhub.service.NotificationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @PostMapping
    public ResponseEntity<NotificationResponse> scheduleNotification(
            @RequestHeader("Idempotency-Key") @NotBlank(message = "Idempotency-Key must not be blank") @Size(max = 255, message = "Idempotency-Key cannot exceed 255 characters") String idempotencyKey,

            @Valid @RequestBody ScheduleNotificationRequest request,

            @AuthenticationPrincipal UserPrincipal principal) {

        Long userId = principal.getUserId();

        NotificationResponse response = notificationService.schedule(request, userId, idempotencyKey);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{notificationId}")
    public ResponseEntity<NotificationResponse> getNotification(@PathVariable Long notificationId,
            @AuthenticationPrincipal UserPrincipal principal) {

        Long userId = principal.getUserId();

        NotificationResponse response = notificationService.getNotification(notificationId, userId);

        return ResponseEntity.ok(response);
    }
}