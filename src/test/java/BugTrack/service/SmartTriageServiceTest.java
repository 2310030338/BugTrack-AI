package BugTrack.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import BugTrack.dto.BugTriageRequest;
import BugTrack.dto.BugTriageResponse;
import BugTrack.model.BugCategory;
import BugTrack.model.Priority;
import BugTrack.model.Severity;

class SmartTriageServiceTest {

    private final SmartTriageService smartTriageService = new SmartTriageService();

    @Test
    void suggestTriage_detectsSecurityCriticalIssue() {
        BugTriageResponse response = smartTriageService.suggestTriage(
                new BugTriageRequest("SQL injection vulnerability", "Users can bypass auth token check"));

        assertEquals(BugCategory.SECURITY, response.getCategory());
        assertEquals(Priority.CRITICAL, response.getPriority());
        assertEquals(Severity.CRITICAL, response.getSeverity());
        assertTrue(response.getExplanation().contains("SECURITY"));
        assertFalse(response.getMatchedKeywords().isEmpty());
    }

    @Test
    void suggestTriage_detectsDatabaseHighIssue() {
        BugTriageResponse response = smartTriageService.suggestTriage(
                new BugTriageRequest("MySQL query failed", "Deadlock occurs during hibernate batch save"));

        assertEquals(BugCategory.DATABASE, response.getCategory());
        assertEquals(Priority.HIGH, response.getPriority());
        assertEquals(Severity.MAJOR, response.getSeverity());
    }

    @Test
    void suggestTriage_detectsUiLowMinorIssue() {
        BugTriageResponse response = smartTriageService.suggestTriage(
                new BugTriageRequest("Button alignment typo", "Minor spacing issue on the UI page"));

        assertEquals(BugCategory.UI, response.getCategory());
        assertEquals(Priority.LOW, response.getPriority());
        assertEquals(Severity.MINOR, response.getSeverity());
    }

    @Test
    void suggestTriage_detectsPerformanceAndBackendAndApiCategories() {
        BugTriageResponse perf = smartTriageService.suggestTriage(
                new BugTriageRequest("Slow export", "High latency and memory spike"));
        assertEquals(BugCategory.PERFORMANCE, perf.getCategory());

        BugTriageResponse api = smartTriageService.suggestTriage(
                new BugTriageRequest("REST endpoint 500 error", "JSON payload fails"));
        assertEquals(BugCategory.API, api.getCategory());
        assertEquals(Priority.HIGH, api.getPriority());

        BugTriageResponse backend = smartTriageService.suggestTriage(
                new BugTriageRequest("NullPointerException in service", "Stacktrace logged on save"));
        assertEquals(BugCategory.BACKEND, backend.getCategory());
    }

    @Test
    void suggestTriage_defaultsWhenNoKeywordsMatchAndRejectsEmptyInput() {
        BugTriageResponse fallback = smartTriageService.suggestTriage(
                new BugTriageRequest("Unexpected behavior", "Something feels off in workflow"));

        assertEquals(BugCategory.OTHER, fallback.getCategory());
        assertEquals(Priority.MEDIUM, fallback.getPriority());
        assertEquals(Severity.MODERATE, fallback.getSeverity());
        assertNotNull(fallback.getExplanation());

        assertThrows(IllegalArgumentException.class,
                () -> smartTriageService.suggestTriage(new BugTriageRequest("   ", "")));
    }
}
