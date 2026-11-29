package com.logiflow.notification.controller;

import com.logiflow.notification.dto.NotificationResponse;
import com.logiflow.notification.dto.SendNotificationRequest;
import com.logiflow.notification.entity.NotificationChannel;
import com.logiflow.notification.entity.NotificationStatus;
import com.logiflow.notification.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @PostMapping({"", "/send"})
    public ResponseEntity<NotificationResponse> sendNotification(
            @Valid @RequestBody SendNotificationRequest request) {
        NotificationResponse response = notificationService.sendNotification(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<NotificationResponse>> getAllNotifications(
            @RequestParam(required = false) String eventType,
            @RequestParam(required = false) NotificationChannel channel,
            @RequestParam(required = false) NotificationStatus status) {
        return ResponseEntity.ok(notificationService.getAllNotifications(eventType, channel, status));
    }

    @GetMapping("/{id:[0-9]+}")
    public ResponseEntity<NotificationResponse> getNotificationById(@PathVariable Long id) {
        return ResponseEntity.ok(notificationService.getNotificationById(id));
    }

    @GetMapping("/reference/{referenceId}")
    public ResponseEntity<List<NotificationResponse>> getNotificationsByReferenceId(
            @PathVariable String referenceId) {
        return ResponseEntity.ok(notificationService.getNotificationsByReferenceId(referenceId));
    }

    @PostMapping("/{id:[0-9]+}/retry")
    public ResponseEntity<NotificationResponse> retryNotification(@PathVariable Long id) {
        return ResponseEntity.ok(notificationService.retryNotification(id));
    }
}
