package BugTrack.service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;

import BugTrack.dto.BugTriageRequest;
import BugTrack.dto.BugTriageResponse;
import BugTrack.model.BugCategory;
import BugTrack.model.Priority;
import BugTrack.model.Severity;

/**
 * Beginner-friendly, keyword-based Smart Bug Triage service.
 * Analyses bug title and description to suggest category, priority, and severity.
 */
@Service
public class SmartTriageService {

    private static final List<CategoryRule> CATEGORY_RULES = List.of(
            new CategoryRule(BugCategory.SECURITY, List.of(
                    "sql injection", "xss", "csrf", "unauthorized", "forbidden",
                    "security", "vulnerability", "breach", "password", "token", "jwt", "auth", "permission")),
            new CategoryRule(BugCategory.DATABASE, List.of(
                    "connection pool", "foreign key", "deadlock", "hibernate", "jpa",
                    "database", "mysql", "sql", "query", "migration", "schema", "table", "db")),
            new CategoryRule(BugCategory.API, List.of(
                    "endpoint", "cors", "webhook", "payload", "rest", "api",
                    "http", "json", "404", "500", "400", "request", "response")),
            new CategoryRule(BugCategory.PERFORMANCE, List.of(
                    "out of memory", "performance", "bottleneck", "timeout", "latency",
                    "memory", "slow", "cpu", "lag", "freeze", "hang", "oom")),
            new CategoryRule(BugCategory.UI, List.of(
                    "responsive", "alignment", "dropdown", "sidebar", "button",
                    "layout", "screen", "modal", "react", "form", "font", "page", "css", "ui")),
            new CategoryRule(BugCategory.BACKEND, List.of(
                    "nullpointer", "stacktrace", "controller", "exception", "backend",
                    "service", "spring", "server", "crash", "thread"))
    );

    private static final List<String> CRITICAL_KEYWORDS = List.of(
            "sql injection", "data loss", "cannot login", "production", "outage",
            "breach", "corrupt", "blocker", "critical", "fatal", "crash", "down", "security");

    private static final List<String> HIGH_KEYWORDS = List.of(
            "unauthorized", "unable to", "exception", "deadlock", "timeout",
            "broken", "failed", "fail", "error", "500", "urgent", "high");

    private static final List<String> LOW_KEYWORDS = List.of(
            "alignment", "cosmetic", "tooltip", "spacing", "color",
            "minor", "label", "typo", "font", "text");

    public BugTriageResponse suggestTriage(BugTriageRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Triage request must not be null");
        }

        String title = request.getTitle() != null ? request.getTitle().trim() : "";
        String description = request.getDescription() != null ? request.getDescription().trim() : "";

        if (title.isEmpty() && description.isEmpty()) {
            throw new IllegalArgumentException("Please provide a bug title or description for triage analysis");
        }

        String combinedText = (title + " " + description).toLowerCase(Locale.ROOT);
        Set<String> allMatchedKeywords = new LinkedHashSet<>();

        CategoryMatch categoryMatch = detectCategory(combinedText);
        allMatchedKeywords.addAll(categoryMatch.keywords());

        ImpactMatch impactMatch = detectPriorityAndSeverity(combinedText);
        allMatchedKeywords.addAll(impactMatch.keywords());

        String explanation = buildExplanation(categoryMatch, impactMatch);

        return new BugTriageResponse(
                categoryMatch.category(),
                impactMatch.priority(),
                impactMatch.severity(),
                explanation,
                new ArrayList<>(allMatchedKeywords));
    }

    private CategoryMatch detectCategory(String text) {
        for (CategoryRule rule : CATEGORY_RULES) {
            List<String> hits = findMatchingKeywords(text, rule.keywords());
            if (!hits.isEmpty()) {
                return new CategoryMatch(rule.category(), hits);
            }
        }
        return new CategoryMatch(BugCategory.OTHER, List.of());
    }

    private ImpactMatch detectPriorityAndSeverity(String text) {
        List<String> criticalHits = findMatchingKeywords(text, CRITICAL_KEYWORDS);
        if (!criticalHits.isEmpty()) {
            return new ImpactMatch(Priority.CRITICAL, Severity.CRITICAL, criticalHits);
        }

        List<String> highHits = findMatchingKeywords(text, HIGH_KEYWORDS);
        if (!highHits.isEmpty()) {
            return new ImpactMatch(Priority.HIGH, Severity.MAJOR, highHits);
        }

        List<String> lowHits = findMatchingKeywords(text, LOW_KEYWORDS);
        if (!lowHits.isEmpty()) {
            return new ImpactMatch(Priority.LOW, Severity.MINOR, lowHits);
        }

        return new ImpactMatch(Priority.MEDIUM, Severity.MODERATE, List.of());
    }

    private List<String> findMatchingKeywords(String text, List<String> keywords) {
        List<String> matched = new ArrayList<>();
        for (String keyword : keywords) {
            if (containsKeyword(text, keyword)) {
                matched.add(keyword);
            }
        }
        return matched;
    }

    private boolean containsKeyword(String text, String keyword) {
        int index = text.indexOf(keyword);
        while (index >= 0) {
            boolean startOk = index == 0 || !Character.isLetterOrDigit(text.charAt(index - 1));
            int end = index + keyword.length();
            boolean endOk = end == text.length() || !Character.isLetterOrDigit(text.charAt(end));
            if (startOk && endOk) {
                return true;
            }
            index = text.indexOf(keyword, index + 1);
        }
        return false;
    }

    private String buildExplanation(CategoryMatch categoryMatch, ImpactMatch impactMatch) {
        StringBuilder sb = new StringBuilder();
        if (!categoryMatch.keywords().isEmpty()) {
            sb.append("Category suggested as ")
                    .append(categoryMatch.category().name())
                    .append(" based on keyword(s): ")
                    .append(String.join(", ", categoryMatch.keywords()))
                    .append(". ");
        } else {
            sb.append("No specific component keywords matched, so category defaulted to OTHER. ");
        }

        if (!impactMatch.keywords().isEmpty()) {
            sb.append("Priority set to ")
                    .append(impactMatch.priority().name())
                    .append(" and severity set to ")
                    .append(impactMatch.severity().name())
                    .append(" due to impact keyword(s): ")
                    .append(String.join(", ", impactMatch.keywords()))
                    .append(".");
        } else {
            sb.append("No urgency keywords matched, so priority defaulted to MEDIUM and severity to MODERATE.");
        }
        return sb.toString();
    }

    private record CategoryRule(BugCategory category, List<String> keywords) {
    }

    private record CategoryMatch(BugCategory category, List<String> keywords) {
    }

    private record ImpactMatch(Priority priority, Severity severity, List<String> keywords) {
    }
}
