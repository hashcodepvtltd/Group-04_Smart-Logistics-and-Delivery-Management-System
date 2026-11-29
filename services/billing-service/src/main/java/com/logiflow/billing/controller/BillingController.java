package com.logiflow.billing.controller;

import com.logiflow.billing.dto.*;
import com.logiflow.billing.entity.InvoiceStatus;
import com.logiflow.billing.service.BillingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/billing")
@RequiredArgsConstructor
public class BillingController {

    private final BillingService billingService;

    @PostMapping("/calculate-shipping")
    public ResponseEntity<ShippingCalculationResponse> calculateShipping(
            @Valid @RequestBody ShippingCalculationRequest request) {
        return ResponseEntity.ok(billingService.calculateShipping(request));
    }

    @PostMapping("/invoices")
    public ResponseEntity<InvoiceResponse> createInvoice(
            @Valid @RequestBody CreateInvoiceRequest request) {
        InvoiceResponse response = billingService.createInvoice(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/invoices")
    public ResponseEntity<List<InvoiceResponse>> getAllInvoices(
            @RequestParam(required = false) InvoiceStatus status,
            @RequestParam(required = false) Long customerId) {
        return ResponseEntity.ok(billingService.getAllInvoices(status, customerId));
    }

    @GetMapping("/invoices/{id:[0-9]+}")
    public ResponseEntity<InvoiceResponse> getInvoiceById(@PathVariable Long id) {
        return ResponseEntity.ok(billingService.getInvoiceById(id));
    }

    @GetMapping("/invoices/order/{orderNumber}")
    public ResponseEntity<InvoiceResponse> getInvoiceByOrderNumber(@PathVariable String orderNumber) {
        return ResponseEntity.ok(billingService.getInvoiceByOrderNumber(orderNumber));
    }

    @PostMapping("/invoices/{id:[0-9]+}/pay")
    public ResponseEntity<InvoiceResponse> payInvoice(
            @PathVariable Long id,
            @Valid @RequestBody PayInvoiceRequest request) {
        return ResponseEntity.ok(billingService.payInvoice(id, request));
    }

    @PostMapping("/invoices/{id:[0-9]+}/cod-reconcile")
    public ResponseEntity<InvoiceResponse> reconcileCod(
            @PathVariable Long id,
            @Valid @RequestBody CodReconcileRequest request) {
        return ResponseEntity.ok(billingService.reconcileCod(id, request));
    }
}
