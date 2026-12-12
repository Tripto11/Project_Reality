package com.projectreality.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Generic HTTP SMS provider. Most Bangladeshi SMS gateways accept a GET/POST
 * with api key, sender id, recipient and message. Adjust the parameter names
 * in buildUrl() to match your provider, or replace this class with your
 * provider's SDK - the rest of the app only depends on SmsSender.
 */
@Service
public class HttpSmsSender implements SmsSender {

    private static final Logger log = LoggerFactory.getLogger(HttpSmsSender.class);

    @Value("${app.sms.provider:}")
    private String provider;
    @Value("${app.sms.api-url:}")
    private String apiUrl;
    @Value("${app.sms.api-key:}")
    private String apiKey;
    @Value("${app.sms.sender-id:ProjectReality}")
    private String senderId;

    @Override
    public boolean isRealProviderConfigured() {
        return "http".equalsIgnoreCase(provider) && !apiUrl.isBlank() && !apiKey.isBlank();
    }

    @Override
    public boolean send(String phone, String message) {
        if (!isRealProviderConfigured()) {
            log.info("SMS demo mode (no provider configured) - code for {} not sent by SMS", phone);
            return false;
        }
        try {
            String url = apiUrl
                    + (apiUrl.contains("?") ? "&" : "?")
                    + "api_key=" + enc(apiKey)
                    + "&senderid=" + enc(senderId)
                    + "&number=" + enc(phone)
                    + "&message=" + enc(message);
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();
            HttpResponse<String> response = HttpClient.newHttpClient()
                    .send(request, HttpResponse.BodyHandlers.ofString());
            boolean ok = response.statusCode() >= 200 && response.statusCode() < 300;
            if (!ok) log.warn("SMS provider returned HTTP {}", response.statusCode());
            return ok;
        } catch (Exception e) {
            log.warn("SMS sending failed: {}", e.getMessage());
            return false;
        }
    }

    private String enc(String s) {
        return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8);
    }
}
