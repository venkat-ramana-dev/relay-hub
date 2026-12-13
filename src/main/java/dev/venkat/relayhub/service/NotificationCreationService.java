package dev.venkat.relayhub.service;

import dev.venkat.relayhub.dto.request.ScheduleNotificationRequest;
import dev.venkat.relayhub.entity.IdempotencyRecord;
import dev.venkat.relayhub.entity.Notification;
import dev.venkat.relayhub.entity.User;
import dev.venkat.relayhub.enums.NotificationStatus;
import dev.venkat.relayhub.exception.IdempotencyConflictException;
import dev.venkat.relayhub.repository.IdempotencyRecordRepository;
import dev.venkat.relayhub.repository.NotificationRepository;
import dev.venkat.relayhub.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class NotificationCreationService {

    private final NotificationRepository notificationRepository;
    private final IdempotencyRecordRepository idempotencyRepository;
    private final UserRepository userRepository;
    private final NotificationHistoryService historyService;

    @Transactional
    public Notification createNotification(
            Long userId,
            ScheduleNotificationRequest request,
            String idempotencyKey) {

        User user = userRepository.getReferenceById(userId);

        Notification notification = Notification.builder()
                .user(user)
                .targetUrl(request.targetUrl())
                .payload(request.payload().toString())
                .status(NotificationStatus.PENDING)
                .retryCount(0)
                .scheduledTime(
                        request.scheduledTime() != null
                                ? request.scheduledTime()
                                : Instant.now()
                )
                .build();

        Notification saved = notificationRepository.save(notification);

        IdempotencyRecord record = IdempotencyRecord.builder()
                .keyName(idempotencyKey)
                .user(user)
                .notification(saved)
                .build();

        try {
            idempotencyRepository.saveAndFlush(record);
        } catch (DataIntegrityViolationException e) {
            throw new IdempotencyConflictException("Idempotency key already exists");
        }

        historyService.logHistory(
                saved,
                null,
                saved.getStatus(),
                "Notification scheduled by client",
                null
        );

        return saved;
    }
}