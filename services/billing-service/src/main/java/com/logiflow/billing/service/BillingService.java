package com.logiflow.billing.service;

import com.logiflow.billing.config.RabbitMQConfig;
import com.logiflow.billing.dto.*;
import com.logiflow.billing.entity.*;
import com.logiflow.billing.event.OrderCreatedEvent;
import com.logiflow.billing.event.PaymentCompletedEvent;
import com.logiflow.billing.exception.InvalidPaymentException;
import com.logiflow.billing.exception.InvoiceNotFoundException;
import com.logiflow.billing.repository.InvoiceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BillingService {

    private final InvoiceRepository invoiceRepository;
    private final RabbitTemplate rabbitTemplate;

    public ShippingCalculationResponse calculateShipping(ShippingCalculationRequest request) {
        log.info("Calculating shipping for weight: {} kg, distance: {} km", request.getWeightKg(), request.getDistanceKm());

        Double volumetricWeight = null;
        if (request.getLengthCm() != null && request.getWidthCm() != null && request.getHeightCm() != null) {
            volumetricWeight = (request.getLengthCm() * request.getWidthCm() * request.getHeightCm()) / 5000.0;
        }

        double chargeableWeight = volumetricWeight != null
                ? Math.max(request.getWeightKg(), volumetricWeight)
                : request.getWeightKg();

        BigDecimal baseFee = BigDecimal.valueOf(5.00).add(BigDecimal.valueOf(chargeableWeight * 2.50))
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal distanceFee = BigDecimal.valueOf(request.getDistanceKm() * 0.50)
                .setScale(2, RoundingMode.HALF_UP);

        ServiceType serviceType = request.getServiceType() != null ? request.getServiceType() : ServiceType.STANDARD;
        BigDecimal serviceFee = BigDecimal.ZERO;
        if (serviceType == ServiceType.EXPRESS) {
            serviceFee = baseFee.add(distanceFee).multiply(BigDecimal.valueOf(0.50)).setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal totalShippingFee = baseFee.add(distanceFee).add(serviceFee).setScale(2, RoundingMode.HALF_UP);

        return ShippingCalculationResponse.builder()
                .actualWeightKg(request.getWeightKg())
                .volumetricWeightKg(volumetricWeight)
                .chargeableWeightKg(chargeableWeight)
                .baseFee(baseFee)
                .distanceFee(distanceFee)
                .serviceFee(serviceFee)
                .totalShippingFee(totalShippingFee)
                .serviceType(serviceType)
                .build();
    }

    @Transactional
    public InvoiceResponse createInvoice(CreateInvoiceRequest request) {
        log.info("Creating invoice for order ID: {}, orderNumber: {}", request.getOrderId(), request.getOrderNumber());

        String invoiceNumber = generateInvoiceNumber();

        BigDecimal taxAmount = request.getTaxAmount() != null
                ? request.getTaxAmount()
                : request.getSubtotal().multiply(BigDecimal.valueOf(0.08)).setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalAmount = request.getSubtotal()
                .add(request.getShippingFee())
                .add(taxAmount)
                .setScale(2, RoundingMode.HALF_UP);

        Invoice invoice = Invoice.builder()
                .invoiceNumber(invoiceNumber)
                .orderId(request.getOrderId())
                .orderNumber(request.getOrderNumber())
                .customerId(request.getCustomerId())
                .subtotal(request.getSubtotal())
                .shippingFee(request.getShippingFee())
                .taxAmount(taxAmount)
                .totalAmount(totalAmount)
                .status(InvoiceStatus.PENDING)
                .paymentMethod(request.getPaymentMethod())
                .transactions(new ArrayList<>())
                .build();

        Invoice saved = invoiceRepository.save(invoice);
        log.info("Invoice created with ID: {}, invoiceNumber: {}", saved.getId(), saved.getInvoiceNumber());
        return mapToInvoiceResponse(saved);
    }

    @Transactional
    public InvoiceResponse createInvoiceFromOrderCreated(OrderCreatedEvent event) {
        log.info("Generating invoice for OrderCreatedEvent order ID: {}, orderNumber: {}",
                event.getOrderId(), event.getOrderNumber());

        String invoiceNumber = generateInvoiceNumber();

        BigDecimal subtotal = event.getTotalAmount() != null ? event.getTotalAmount() : BigDecimal.ZERO;
        BigDecimal shippingFee = BigDecimal.valueOf(15.00);
        BigDecimal taxAmount = subtotal.multiply(BigDecimal.valueOf(0.08)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalAmount = subtotal.add(shippingFee).add(taxAmount).setScale(2, RoundingMode.HALF_UP);

        Invoice invoice = Invoice.builder()
                .invoiceNumber(invoiceNumber)
                .orderId(event.getOrderId())
                .orderNumber(event.getOrderNumber())
                .customerId(event.getCustomerId() != null ? event.getCustomerId() : 0L)
                .subtotal(subtotal)
                .shippingFee(shippingFee)
                .taxAmount(taxAmount)
                .totalAmount(totalAmount)
                .status(InvoiceStatus.PENDING)
                .paymentMethod(PaymentMethod.CARD)
                .transactions(new ArrayList<>())
                .build();

        Invoice saved = invoiceRepository.save(invoice);
        log.info("Auto-generated invoice ID: {}, number: {}", saved.getId(), saved.getInvoiceNumber());
        return mapToInvoiceResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<InvoiceResponse> getAllInvoices(InvoiceStatus status, Long customerId) {
        List<Invoice> invoices;
        if (status != null && customerId != null) {
            invoices = invoiceRepository.findByCustomerIdAndStatus(customerId, status);
        } else if (status != null) {
            invoices = invoiceRepository.findByStatus(status);
        } else if (customerId != null) {
            invoices = invoiceRepository.findByCustomerId(customerId);
        } else {
            invoices = invoiceRepository.findAll();
        }

        return invoices.stream()
                .map(this::mapToInvoiceResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceById(Long id) {
        Invoice invoice = invoiceRepository.findById(id)
                .orElseThrow(() -> new InvoiceNotFoundException("Invoice not found with id: " + id));
        return mapToInvoiceResponse(invoice);
    }

    @Transactional(readOnly = true)
    public InvoiceResponse getInvoiceByOrderNumber(String orderNumber) {
        Invoice invoice = invoiceRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new InvoiceNotFoundException("Invoice not found for order number: " + orderNumber));
        return mapToInvoiceResponse(invoice);
    }

    @Transactional
    public InvoiceResponse payInvoice(Long invoiceId, PayInvoiceRequest request) {
        log.info("Processing payment for invoice ID: {}, amount: {}", invoiceId, request.getAmount());

        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new InvoiceNotFoundException("Invoice not found with id: " + invoiceId));

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new InvalidPaymentException("Invoice is already paid");
        }

        if (request.getAmount().compareTo(invoice.getTotalAmount()) < 0) {
            throw new InvalidPaymentException("Payment amount (" + request.getAmount() +
                    ") is less than invoice total (" + invoice.getTotalAmount() + ")");
        }

        String txnRef = request.getTransactionReference() != null
                ? request.getTransactionReference()
                : "TXN-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();

        PaymentTransaction transaction = PaymentTransaction.builder()
                .transactionReference(txnRef)
                .amount(request.getAmount())
                .paymentMethod(request.getPaymentMethod())
                .status(PaymentTransactionStatus.SUCCESS)
                .paidAt(LocalDateTime.now())
                .build();

        invoice.addTransaction(transaction);
        invoice.setStatus(InvoiceStatus.PAID);
        invoice.setPaymentMethod(request.getPaymentMethod());
        invoice.setPaidAt(LocalDateTime.now());

        Invoice saved = invoiceRepository.save(invoice);
        log.info("Invoice ID: {} marked PAID with txnRef: {}", saved.getId(), txnRef);

        publishPaymentCompletedEvent(saved, request.getAmount(), request.getPaymentMethod());

        return mapToInvoiceResponse(saved);
    }

    @Transactional
    public InvoiceResponse reconcileCod(Long invoiceId, CodReconcileRequest request) {
        log.info("Processing COD reconciliation for invoice ID: {} by driver ID: {}", invoiceId, request.getDriverId());

        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new InvoiceNotFoundException("Invoice not found with id: " + invoiceId));

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw new InvalidPaymentException("Invoice is already paid");
        }

        if (request.getAmount().compareTo(invoice.getTotalAmount()) < 0) {
            throw new InvalidPaymentException("Reconciled amount (" + request.getAmount() +
                    ") is less than invoice total (" + invoice.getTotalAmount() + ")");
        }

        String txnRef = "COD-" + System.currentTimeMillis() + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();

        PaymentTransaction transaction = PaymentTransaction.builder()
                .transactionReference(txnRef)
                .amount(request.getAmount())
                .paymentMethod(PaymentMethod.COD)
                .status(PaymentTransactionStatus.SUCCESS)
                .collectedByDriverId(request.getDriverId())
                .paidAt(LocalDateTime.now())
                .build();

        invoice.addTransaction(transaction);
        invoice.setStatus(InvoiceStatus.PAID);
        invoice.setPaymentMethod(PaymentMethod.COD);
        invoice.setPaidAt(LocalDateTime.now());

        Invoice saved = invoiceRepository.save(invoice);
        log.info("Invoice ID: {} COD reconciled by driver: {}", saved.getId(), request.getDriverId());

        publishPaymentCompletedEvent(saved, request.getAmount(), PaymentMethod.COD);

        return mapToInvoiceResponse(saved);
    }

    private void publishPaymentCompletedEvent(Invoice invoice, BigDecimal amount, PaymentMethod method) {
        try {
            PaymentCompletedEvent event = PaymentCompletedEvent.builder()
                    .invoiceId(invoice.getId())
                    .invoiceNumber(invoice.getInvoiceNumber())
                    .orderId(invoice.getOrderId())
                    .orderNumber(invoice.getOrderNumber())
                    .amount(amount)
                    .paymentMethod(method)
                    .paidAt(LocalDateTime.now())
                    .build();

            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.EXCHANGE_NAME,
                    RabbitMQConfig.ROUTING_KEY_PAYMENT_COMPLETED,
                    event
            );
            log.info("Published PaymentCompletedEvent for invoice: {}", invoice.getInvoiceNumber());
        } catch (Exception ex) {
            log.error("Failed to publish PaymentCompletedEvent for invoice: {}", invoice.getInvoiceNumber(), ex);
        }
    }

    private String generateInvoiceNumber() {
        return "INV-2026-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    public InvoiceResponse mapToInvoiceResponse(Invoice invoice) {
        List<PaymentTransactionResponse> txnResponses = invoice.getTransactions() != null
                ? invoice.getTransactions().stream()
                        .map(t -> PaymentTransactionResponse.builder()
                                .id(t.getId())
                                .transactionReference(t.getTransactionReference())
                                .amount(t.getAmount())
                                .paymentMethod(t.getPaymentMethod())
                                .status(t.getStatus())
                                .collectedByDriverId(t.getCollectedByDriverId())
                                .paidAt(t.getPaidAt())
                                .build())
                        .collect(Collectors.toList())
                : new ArrayList<>();

        return InvoiceResponse.builder()
                .id(invoice.getId())
                .invoiceNumber(invoice.getInvoiceNumber())
                .orderId(invoice.getOrderId())
                .orderNumber(invoice.getOrderNumber())
                .customerId(invoice.getCustomerId())
                .subtotal(invoice.getSubtotal())
                .shippingFee(invoice.getShippingFee())
                .taxAmount(invoice.getTaxAmount())
                .totalAmount(invoice.getTotalAmount())
                .status(invoice.getStatus())
                .paymentMethod(invoice.getPaymentMethod())
                .issuedAt(invoice.getIssuedAt())
                .paidAt(invoice.getPaidAt())
                .updatedAt(invoice.getUpdatedAt())
                .transactions(txnResponses)
                .build();
    }
}
