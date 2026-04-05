package com.fees.service;

import com.fees.config.AppConfig;
import com.fees.exception.InvalidSignatureException;
import com.fees.util.ChecksumUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WebhookServiceTest {

    @Mock private AppConfig appConfig;
    @Mock private com.fees.repository.InvoiceRepository invoiceRepository;
    @Mock private com.fees.repository.PaymentRepository paymentRepository;

    @InjectMocks private WebhookService webhookService;

    private static final String SECRET = "test-secret-key";

    @Test
    @DisplayName("Valid HMAC signature passes verification")
    void validSignature() {
        when(appConfig.getWebhookSecret()).thenReturn(SECRET);
        String payload = "{\"event\":\"payment.success\"}";
        String signature = ChecksumUtil.hmacSha256(SECRET, payload);

        assertThatCode(() -> webhookService.verifySignature(payload, signature))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Invalid HMAC signature throws InvalidSignatureException")
    void invalidSignature() {
        when(appConfig.getWebhookSecret()).thenReturn(SECRET);
        String payload = "{\"event\":\"payment.success\"}";

        assertThatThrownBy(() -> webhookService.verifySignature(payload, "bad-signature"))
                .isInstanceOf(InvalidSignatureException.class);
    }

    @Test
    @DisplayName("Missing signature throws InvalidSignatureException — no secret needed")
    void missingSignature() {
        assertThatThrownBy(() -> webhookService.verifySignature("{}", null))
                .isInstanceOf(InvalidSignatureException.class)
                .hasMessageContaining("missing");
    }
}
