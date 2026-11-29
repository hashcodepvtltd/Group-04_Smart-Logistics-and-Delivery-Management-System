package com.logiflow.notification.service;

import com.logiflow.notification.entity.Notification;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class NotificationDispatcher {

    public void dispatch(Notification notification) {
        switch (notification.getChannel()) {
            case EMAIL:
                log.info("\n======================================================\n" +
                                "[EMAIL DISPATCH]\n" +
                                "To: {}\n" +
                                "Subject: {}\n" +
                                "Body: {}\n" +
                                "Reference: {}\n" +
                                "======================================================",
                        notification.getRecipientEmail() != null ? notification.getRecipientEmail() : "customer@logiflow.io",
                        notification.getSubject(),
                        notification.getMessage(),
                        notification.getReferenceId()
                );
                break;

            case SMS:
                log.info("\n======================================================\n" +
                                "[SMS DISPATCH]\n" +
                                "To: {}\n" +
                                "Message: {}\n" +
                                "Reference: {}\n" +
                                "======================================================",
                        notification.getRecipientPhone() != null ? notification.getRecipientPhone() : "+94-77-0000000",
                        notification.getMessage(),
                        notification.getReferenceId()
                );
                break;

            case PUSH:
                log.info("\n======================================================\n" +
                                "[PUSH NOTIFICATION]\n" +
                                "Recipient ID: {}\n" +
                                "Subject: {}\n" +
                                "Message: {}\n" +
                                "Reference: {}\n" +
                                "======================================================",
                        notification.getRecipientId() != null ? notification.getRecipientId() : 0L,
                        notification.getSubject(),
                        notification.getMessage(),
                        notification.getReferenceId()
                );
                break;
        }
    }
}
