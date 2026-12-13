package dev.venkat.relayhub.projection;

import dev.venkat.relayhub.enums.NotificationStatus;

public interface NotificationStatusCountProjection {
    NotificationStatus getStatus();
    long getCount();
}
