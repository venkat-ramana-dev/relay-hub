package dev.venkat.relayhub.worker;

import dev.venkat.relayhub.dto.internal.DeliveryResult;
import dev.venkat.relayhub.dto.internal.ProcessNotificationDto;
import dev.venkat.relayhub.service.DeliveryService;
import dev.venkat.relayhub.service.NotificationProcessor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.Executor;

@Component
@Slf4j
public class NotificationWorker {

    private final NotificationProcessor notificationProcessor;
    private final DeliveryService deliveryService;
    private final Executor notificationDeliveryExecutor;

    @Value("${relayhub.worker.batch-size:10}")
    private int batchSize;

    public NotificationWorker(
            NotificationProcessor notificationProcessor,
            DeliveryService deliveryService,
            @Qualifier("notificationDeliveryExecutor") Executor notificationDeliveryExecutor) {
        this.notificationProcessor = notificationProcessor;
        this.deliveryService = deliveryService;
        this.notificationDeliveryExecutor = notificationDeliveryExecutor;
    }

    @Scheduled(fixedDelayString = "${relayhub.worker.poll-interval}")
    public void pollNotifications() {

        List<ProcessNotificationDto> batch = notificationProcessor.fetchAndClaimBatch(batchSize);

        if (!batch.isEmpty()) {
            log.info("Worker picked up {} notifications for processing", batch.size());
        }

        for (ProcessNotificationDto notification : batch) {
            notificationDeliveryExecutor.execute(() -> {
                try {
                    DeliveryResult result = deliveryService.deliver(notification);
                    notificationProcessor.finalizeDelivery(notification.id(), result);
                } catch (Exception e) {
                    log.error("Unhandled exception processing notification ID: {}", notification.id(), e);
                }
            });
        }
    }

}