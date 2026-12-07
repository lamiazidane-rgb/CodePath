package com.pylo.service;

import java.time.LocalDateTime;

public record LearnerNotification(
        String title,
        String detail,
        String icon,
        LocalDateTime time,
        boolean read
) {
    public LearnerNotification withRead(boolean value) {
        return new LearnerNotification(title, detail, icon, time, value);
    }
}
