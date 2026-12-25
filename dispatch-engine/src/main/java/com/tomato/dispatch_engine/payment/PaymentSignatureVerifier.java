package com.tomato.dispatch_engine.payment;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.util.HexFormat;

@Component
public class PaymentSignatureVerifier {

    private final String webhookSecret;

    private static final long TOLERANCE_SECONDS = 300;

    public PaymentSignatureVerifier(
            @Value("${app.payment.webhook-secret}")
            String webhookSecret
    ) {
        this.webhookSecret = webhookSecret;
    }

    public void verify(
            String signatureHeader,
            byte[] rawBody
    ) {

        if (signatureHeader == null ||
                signatureHeader.isBlank()) {
            throw invalidSignature();
        }

        String timestamp = null;
        String signature = null;

        for (String part : signatureHeader.split(",")) {

            String[] pair = part.trim().split("=", 2);

            if (pair.length != 2) {
                throw invalidSignature();
            }

            if (pair[0].equals("t")) {

                if (timestamp != null) {
                    throw invalidSignature();
                }

                timestamp = pair[1];

            } else if (pair[0].equals("v1")) {

                if (signature != null) {
                    throw invalidSignature();
                }

                signature = pair[1];
            }
        }

        if (timestamp == null || signature == null) {
            throw invalidSignature();
        }

        long timestampValue;

        try {
            timestampValue = Long.parseLong(timestamp);
        } catch (NumberFormatException e) {
            throw invalidSignature();
        }

        long now = Instant.now().getEpochSecond();

        if (timestampValue < now - TOLERANCE_SECONDS ||
                timestampValue > now + TOLERANCE_SECONDS) {

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Webhook timestamp expired or invalid"
            );
        }

        byte[] receivedSignature;

        try {

            receivedSignature =
                    HexFormat.of().parseHex(signature);

        } catch (IllegalArgumentException e) {
            throw invalidSignature();
        }

        byte[] expectedSignature =
                generateSignature(timestamp, rawBody);

        if (!MessageDigest.isEqual(
                expectedSignature,
                receivedSignature)) {

            throw invalidSignature();
        }
    }

    private byte[] generateSignature(
            String timestamp,
            byte[] rawBody
    ) {

        try {

            Mac mac = Mac.getInstance("HmacSHA256");

            SecretKeySpec secretKey = new SecretKeySpec(
                    webhookSecret.getBytes(
                            StandardCharsets.UTF_8
                    ),
                    "HmacSHA256"
            );

            mac.init(secretKey);

            mac.update(
                    (timestamp + ".").getBytes(
                            StandardCharsets.UTF_8
                    )
            );

            return mac.doFinal(rawBody);

        } catch (GeneralSecurityException e) {

            throw new IllegalStateException(
                    "Unable to verify payment signature",
                    e
            );
        }
    }

    private ResponseStatusException invalidSignature() {

        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid webhook signature"
        );
    }
}