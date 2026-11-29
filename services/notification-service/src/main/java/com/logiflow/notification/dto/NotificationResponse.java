package com.logiflow.notification.dto;

import com.logiflow.notification.entity.NotificationChannel;
import com.logiflow.notification.entity.NotificationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {
    private Long id;
    private Long recipientId;
    private String recipientEmail;
    private String recipientPhone;
    private NotificationChannel channel;
    private String eventType;
    private String referenceId;
    private String subject;
    private String message;
    private NotificationStatus status;
    private String errorMessage;
    private LocalDateTime sentAt;
    private LocalDateTime createdAt;
}
