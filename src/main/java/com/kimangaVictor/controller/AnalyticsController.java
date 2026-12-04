package com.kimangaVictor.controller;

import com.kimangaVictor.dto.request.AnalyticsEventRequest;
import com.kimangaVictor.service.AnalyticsService;
import com.kimangaVictor.service.RateLimitService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsController.class);

    private final AnalyticsService analyticsService;
    private final RateLimitService rateLimitService;
    private final JsonMapper jsonMapper;
    private final Validator validator;

    /**
     * Fire and forget. Always answers 202 even when the client is over its limit or the body is
     * malformed, because a dropped metric is never worth showing the visitor an error.
     *
     * <p>Accepts {@code text/plain} as well as JSON so the frontend can use
     * {@code navigator.sendBeacon} with a plain-text blob: that is a CORS simple request and skips
     * the preflight. The body is JSON either way, so it is read as a string and parsed here.
     */
    @PostMapping(value = "/event", consumes = {MediaType.APPLICATION_JSON_VALUE, MediaType.TEXT_PLAIN_VALUE})
    public ResponseEntity<Void> record(@RequestBody(required = false) String body,
                                       HttpServletRequest httpRequest) {
        AnalyticsEventRequest request = parse(body);
        if (request != null) {
            String clientKey = RateLimitService.clientKey(httpRequest);
            if (rateLimitService.allowAnalytics(clientKey)) {
                analyticsService.record(request, clientKey);
            }
        }
        return ResponseEntity.status(HttpStatus.ACCEPTED).build();
    }

    /** Returns the event, or null when the body is missing, not JSON, or fails validation. */
    private AnalyticsEventRequest parse(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            AnalyticsEventRequest request = jsonMapper.readValue(body, AnalyticsEventRequest.class);
            if (request == null || !validator.validate(request).isEmpty()) {
                return null;
            }
            return request;
        } catch (JacksonException e) {
            log.debug("Discarding malformed analytics event: {}", e.getOriginalMessage());
            return null;
        }
    }
}
