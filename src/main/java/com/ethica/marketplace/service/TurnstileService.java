package com.ethica.marketplace.service;

import com.ethica.marketplace.exception.TurnstileVerificationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TurnstileService {

    private static final Logger log = LoggerFactory.getLogger(TurnstileService.class);
    private static final String CLOUDFLARE_TEST_SECRET = "1x0000000000000000000000000000000AA";

    private final boolean enabled;
    private final String secretKey;
    private final Set<String> allowedHostnames;
    private final String verifyUrl;
    private final RestClient restClient;

    public TurnstileService(
            @Value("${app.turnstile.enabled:true}") boolean enabled,
            @Value("${app.turnstile.secret-key:}") String secretKey,
            @Value("${app.turnstile.allowed-hostnames:}") String allowedHostnames,
            @Value("${app.turnstile.verify-url:https://challenges.cloudflare.com/turnstile/v0/siteverify}") String verifyUrl) {
        this.enabled = enabled;
        this.secretKey = secretKey;
        this.allowedHostnames = Arrays.stream(allowedHostnames.split(","))
                .map(String::trim)
                .filter(hostname -> !hostname.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
        this.verifyUrl = verifyUrl;

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(5));
        requestFactory.setReadTimeout(Duration.ofSeconds(10));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    public void verifyToken(String token, String clientIp, String expectedAction) {
        if (!enabled) return;

        if (token == null || token.isBlank() || token.length() > 2048) {
            throw new TurnstileVerificationException("A valid bot verification token is required.");
        }
        if (secretKey.isBlank()) {
            throw new TurnstileVerificationException("Bot verification is not configured.");
        }

        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("secret", secretKey);
        form.add("response", token);
        form.add("remoteip", clientIp == null ? "" : clientIp);

        SiteVerifyResponse response;
        try {
            response = restClient.post()
                    .uri(verifyUrl)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(SiteVerifyResponse.class);
        } catch (RestClientException ex) {
            log.warn("Turnstile Siteverify request failed: {}", ex.getClass().getSimpleName());
            throw new TurnstileVerificationException("Bot verification could not be completed. Please try again.");
        }

        if (response == null) {
            log.warn("Turnstile Siteverify returned an empty response");
            throw new TurnstileVerificationException("Bot verification failed. Please try again.");
        }
        if (!response.success()) {
            log.warn("Turnstile verification rejected: errorCodes={}", response.errorCodes());
            throw new TurnstileVerificationException("Bot verification failed. Please try again.");
        }
        if (response.hostname() == null || !allowedHostnames.contains(response.hostname())) {
            log.warn("Turnstile hostname mismatch: received={}, allowed={}",
                    response.hostname(), allowedHostnames);
            throw new TurnstileVerificationException("Bot verification failed for this hostname.");
        }
        if (!CLOUDFLARE_TEST_SECRET.equals(secretKey)
                && !expectedAction.equals(response.action())) {
            log.warn("Turnstile action mismatch: expected={}, received={}",
                    expectedAction, response.action());
            throw new TurnstileVerificationException("Bot verification action did not match this request.");
        }
    }

    private record SiteVerifyResponse(boolean success, String hostname, String action, String[] errorCodes) {}
}
