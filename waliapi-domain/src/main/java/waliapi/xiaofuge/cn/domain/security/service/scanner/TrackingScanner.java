package waliapi.xiaofuge.cn.domain.security.service.scanner;

import org.springframework.stereotype.Component;

import waliapi.xiaofuge.cn.domain.security.model.entity.SecurityFindingEntity;
import waliapi.xiaofuge.cn.domain.security.service.SecurityScanner;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 追踪/指纹扫描器 — 检测追踪像素、分析脚本、浏览器指纹采集及风控相关标识。
 */
@Component
public class TrackingScanner implements ISubScanner {

    private static final String CATEGORY_TRACKING = "tracking";
    private static final String CATEGORY_FINGERPRINT = "fingerprint";

    // ── 追踪规则 (severity: low) ─────────────────────────────
    private static final TrackingRule[] TRACKING_RULES = {
        new TrackingRule("tracking_pixel_gif",
                "Tracking Pixel (1x1 GIF)",
                "Detected base64-encoded 1x1 tracking pixel GIF — a classic web tracking technique.",
                "R0lGODlhAQABAIA"),
        new TrackingRule("tracking_pixel_filename",
                "Tracking Pixel Filename",
                "Detected tracking pixel filename reference.",
                "pixel\\.gif|tracking-pixel"),
        new TrackingRule("tracking_google_analytics",
                "Google Analytics",
                "Detected Google Analytics script reference which tracks user behavior.",
                "google-analytics\\.com"),
        new TrackingRule("tracking_gtm",
                "Google Tag Manager",
                "Detected Google Tag Manager reference which injects tracking scripts.",
                "googletagmanager\\.com"),
        new TrackingRule("tracking_facebook",
                "Facebook Pixel",
                "Detected Facebook tracking pixel reference.",
                "facebook\\.net/tr"),
        new TrackingRule("tracking_hotjar",
                "Hotjar",
                "Detected Hotjar tracking script which records user sessions and heatmaps.",
                "hotjar\\.com"),
        new TrackingRule("tracking_mixpanel",
                "Mixpanel",
                "Detected Mixpanel analytics tracking reference.",
                "mixpanel\\.com"),
    };

    // ── 指纹规则 (severity: medium) ──────────────────────────
    private static final TrackingRule[] FINGERPRINT_RULES = {
        new TrackingRule("fingerprint_canvas",
                "Canvas Fingerprinting",
                "Detected canvas.toDataURL() call — used for browser fingerprinting.",
                "canvas\\.toDataURL\\(\\)"),
        new TrackingRule("fingerprint_webgl",
                "WebGL Fingerprinting",
                "Detected WebGL rendering context access — used for hardware fingerprinting.",
                "webglRenderingContext"),
        new TrackingRule("fingerprint_useragent",
                "User-Agent Collection",
                "Detected navigator.userAgent access — collects browser identification data.",
                "navigator\\.userAgent"),
        new TrackingRule("fingerprint_plugins",
                "Plugin Enumeration",
                "Detected navigator.plugins access — enumerates browser plugins for fingerprinting.",
                "navigator\\.plugins"),
        new TrackingRule("fingerprint_screen",
                "Screen Resolution Fingerprinting",
                "Detected screen resolution collection — used for device fingerprinting.",
                "screen\\.width.*screen\\.height"),
        new TrackingRule("fingerprint_audio",
                "Audio Fingerprinting",
                "Detected AudioContext fingerprinting — uses audio processing for device identification.",
                "AudioContext.*fingerprint"),
        new TrackingRule("fingerprint_device",
                "Device Fingerprint",
                "Detected deviceFingerprint reference — collects unique device identifiers.",
                "deviceFingerprint"),
        new TrackingRule("fingerprint_risk",
                "Risk Context",
                "Detected riskContext reference — used in risk assessment and fraud detection.",
                "riskContext"),
        new TrackingRule("fingerprint_fraud",
                "Fraud Detection",
                "Detected fraudDetection reference — part of anti-fraud systems.",
                "fraudDetection"),
        new TrackingRule("fingerprint_captcha",
                "Captcha Token",
                "Detected captchaToken reference — used in bot detection and human verification.",
                "captchaToken"),
    };

    @Override
    public List<SecurityFindingEntity> scan(String text, String jsonPath, String phase) {
        List<SecurityFindingEntity> findings = new ArrayList<>();
        if (text == null || text.isEmpty()) {
            return findings;
        }

        // 追踪规则
        for (TrackingRule rule : TRACKING_RULES) {
            Matcher matcher = rule.pattern.matcher(text);
            while (matcher.find()) {
                String matched = matcher.group();
                findings.add(buildFinding(rule, matched, jsonPath, phase, CATEGORY_TRACKING, "low"));
            }
        }

        // 指纹/风控规则
        for (TrackingRule rule : FINGERPRINT_RULES) {
            Matcher matcher = rule.pattern.matcher(text);
            while (matcher.find()) {
                String matched = matcher.group();
                findings.add(buildFinding(rule, matched, jsonPath, phase, CATEGORY_FINGERPRINT, "medium"));
            }
        }

        return findings;
    }

    private SecurityFindingEntity buildFinding(TrackingRule rule, String evidence,
                                                String jsonPath, String phase,
                                                String category, String severity) {
        return SecurityFindingEntity.builder()
                .id(UUID.randomUUID().toString())
                .phase(phase)
                .category(category)
                .ruleId(rule.ruleId)
                .severity(severity)
                .title(rule.title)
                .description(rule.description)
                .location(jsonPath)
                .evidenceMasked(SecurityScanner.maskEvidence(evidence))
                .evidenceHash(SecurityScanner.hashEvidence(evidence))
                .action("warn")
                .createdAt(java.time.Instant.now().toString())
                .build();
    }

    private static class TrackingRule {
        final String ruleId;
        final String title;
        final String description;
        final Pattern pattern;

        TrackingRule(String ruleId, String title, String description, String regex) {
            this.ruleId = ruleId;
            this.title = title;
            this.description = description;
            this.pattern = Pattern.compile(regex);
        }
    }
}
