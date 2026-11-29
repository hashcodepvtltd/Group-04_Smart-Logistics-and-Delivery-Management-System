package com.logiflow.notification.repository;

import com.logiflow.notification.entity.Notification;
import com.logiflow.notification.entity.NotificationChannel;
import com.logiflow.notification.entity.NotificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByReferenceId(String referenceId);

    List<Notification> findByEventType(String eventType);

    List<Notification> findByChannel(NotificationChannel channel);

    List<Notification> findByStatus(NotificationStatus status);

    List<Notification> findByRecipientId(Long recipientId);
}
