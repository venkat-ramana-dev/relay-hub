package dev.venkat.relayhub.service;

import dev.venkat.relayhub.dto.request.AuthRegisterRequest;
import dev.venkat.relayhub.dto.response.AdminCreatedResponse;
import dev.venkat.relayhub.dto.response.NotificationResponse;
import dev.venkat.relayhub.dto.response.SystemMetricsResponse;
import dev.venkat.relayhub.entity.User;
import dev.venkat.relayhub.enums.NotificationStatus;
import dev.venkat.relayhub.mapper.NotificationMapper;
import dev.venkat.relayhub.projection.NotificationStatusCountProjection;
import dev.venkat.relayhub.repository.NotificationRepository;
import dev.venkat.relayhub.util.ApiKeyGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final NotificationRepository notificationRepository;
    private final NotificationMapper notificationMapper;
    private final UserService userService;
    private final ApiKeyGenerator apiKeyGenerator;

    public AdminCreatedResponse registerAdmin(AuthRegisterRequest request) {
        String rawApiKey = apiKeyGenerator.generate();

        User newAdmin = userService.createAdmin(request, rawApiKey);

        return new AdminCreatedResponse(
                "Admin created successfully",
                newAdmin.getId(),
                newAdmin.getEmail(),
                newAdmin.getRole(),
                rawApiKey
        );
    }

    @Transactional(readOnly = true)
    public SystemMetricsResponse getSystemMetrics() {
        List<NotificationStatusCountProjection> counts = notificationRepository.countNotificationsByStatus();

        Map<NotificationStatus, Long> countByStatus = new EnumMap<>(NotificationStatus.class);
        for (NotificationStatusCountProjection entry : counts) {
            countByStatus.put(entry.getStatus(), entry.getCount());
        }

        return new SystemMetricsResponse(
                countByStatus.getOrDefault(NotificationStatus.PENDING, 0L),
                countByStatus.getOrDefault(NotificationStatus.PROCESSING, 0L),
                countByStatus.getOrDefault(NotificationStatus.RETRYING, 0L),
                countByStatus.getOrDefault(NotificationStatus.SUCCESS, 0L),
                countByStatus.getOrDefault(NotificationStatus.DEAD, 0L)
        );
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> getAllSystemNotifications(Pageable pageable) {
        return notificationRepository.findAll(pageable)
                .map(notificationMapper::mapToResponse);
    }
}