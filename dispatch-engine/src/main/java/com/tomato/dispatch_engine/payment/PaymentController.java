package com.tomato.dispatch_engine.payment;

import tools.jackson.databind.ObjectMapper;

import jakarta.validation.Validator;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentSignatureVerifier signatureVerifier;

    private final PaymentService paymentService;

    private final ObjectMapper objectMapper;

    private final Validator validator;

    public PaymentController(
            PaymentSignatureVerifier signatureVerifier,
            PaymentService paymentService,
            ObjectMapper objectMapper,
            Validator validator
    ) {

        this.signatureVerifier = signatureVerifier;
        this.paymentService = paymentService;
        this.objectMapper = objectMapper;
        this.validator = validator;
    }

    @PostMapping(
            value = "/webhook",
            consumes = "application/json"
    )
    public ResponseEntity<Map<String, String>> webhook(

            @RequestHeader(
                    value = "X-Signature",
                    required = false
            )
            String signature,

            @RequestBody byte[] rawBody
    ) {

        signatureVerifier.verify(signature, rawBody);

        PaymentWebhookRequest request;

        try {

            request = objectMapper.readValue(
                    rawBody,
                    PaymentWebhookRequest.class
            );

        } catch (Exception e) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid payment webhook body"
            );
        }

        if (request == null ||
                !validator.validate(request).isEmpty()) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid payment webhook data"
            );
        }

        paymentService.processPayment(request);

        return ResponseEntity.ok(
                Map.of("status", "success")
        );
    }
}