package com.logiflow.notification.dto;

import com.logiflow.notification.entity.NotificationChannel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SendNotificationRequest {

    @NotNull(message = "Notification channel is required")
    private NotificationChannel channel;

    private String recipientEmail;
    private String recipientPhone;
    private Long recipientId;

    @NotBlank(message = "Subject is required")
    private String subject;

    @NotBlank(message = "Message is required")
    private String message;

    private String referenceId;

    @Builder.Default
    private String eventType = "MANUAL";
}
