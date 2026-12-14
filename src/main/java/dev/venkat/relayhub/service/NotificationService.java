package dev.venkat.relayhub.service;

import dev.venkat.relayhub.dto.request.ScheduleNotificationRequest;
import dev.venkat.relayhub.dto.response.NotificationResponse;
import dev.venkat.relayhub.entity.IdempotencyRecord;
import dev.venkat.relayhub.entity.Notification;
import dev.venkat.relayhub.enums.NotificationStatus;
import dev.venkat.relayhub.exception.IdempotencyConflictException;
import dev.venkat.relayhub.exception.IdempotencyRaceRecoveryException;
import dev.venkat.relayhub.exception.NotificationNotFoundException;
import dev.venkat.relayhub.mapper.NotificationMapper;
import dev.venkat.relayhub.repository.IdempotencyRecordRepository;
import dev.venkat.relayhub.repository.NotificationRepository;
import dev.venkat.relayhub.security.WebhookUrlValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final IdempotencyRecordRepository idempotencyRepository;
    private final NotificationMapper notificationMapper;
    private final WebhookUrlValidator webhookUrlValidator;
    private final NotificationCreationService notificationCreationService;

    public NotificationResponse schedule(ScheduleNotificationRequest request, Long userId, String idempotencyKey) {

        webhookUrlValidator.validate(request.targetUrl());

        log.info("Scheduling Notification for user ID: {}", userId);

        Optional<IdempotencyRecord> existingRecord = idempotencyRepository.findByKeyNameAndUser_Id(idempotencyKey, userId);
        if (existingRecord.isPresent()) {
            log.warn("Idempotency hit! Returning cached notification for key: {}", idempotencyKey);
            return notificationMapper.mapToResponse(existingRecord.get().getNotification());
        }

        try {
            Notification saved =
                    notificationCreationService.createNotification(
                            userId,
                            request,
                            idempotencyKey);

            return notificationMapper.mapToResponse(saved);

        } catch (IdempotencyConflictException e) {

            log.warn("Idempotency race detected for key: {}", idempotencyKey);

            IdempotencyRecord raceRecord = idempotencyRepository.findByKeyNameAndUser_Id(idempotencyKey, userId)
                            .orElseThrow(() -> new IdempotencyRaceRecoveryException("Failed to recover idempotency race for key: " + idempotencyKey));

            return notificationMapper.mapToResponse(raceRecord.getNotification());
        }
    }

    @Transactional(readOnly = true)
    public NotificationResponse getNotification(Long notificationId, Long userId) {

        log.info("Attempting to fetch notification {} of user ID {}", notificationId, userId);

        Notification notification = notificationRepository.findByIdAndUser_Id(notificationId, userId)
                .orElseThrow(() -> new NotificationNotFoundException("Notification not found or access denied. Notification Id: " + notificationId));

        return notificationMapper.mapToResponse(notification);
    }
}
