package com.onlineexam.platform.dto;

public record AadhaarVerificationRequest(
        String aadhaarLastFour,
        Boolean biometricConsent
) {
}
