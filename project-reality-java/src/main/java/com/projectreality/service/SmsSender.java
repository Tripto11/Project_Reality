package com.projectreality.service;

/**
 * SMS sending for phone OTP. Configure a real provider with environment
 * variables (SMS_PROVIDER=http, SMS_API_URL, SMS_API_KEY, SMS_SENDER_ID).
 * With no provider configured the app runs in honest demo mode: the code is
 * shown in-app and clearly labelled, never pretending an SMS was sent.
 */
public interface SmsSender {
    /** @return true if a real SMS was handed to a provider. */
    boolean send(String phone, String message);

    boolean isRealProviderConfigured();
}
