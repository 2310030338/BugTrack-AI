package BugTrack.dto;

import java.util.List;

import BugTrack.model.BugCategory;
import BugTrack.model.Priority;
import BugTrack.model.Severity;

/**
 * Response payload containing suggested bug classification and explanation.
 */
public class BugTriageResponse {

    private BugCategory category;
    private Priority priority;
    private Severity severity;
    private String explanation;
    private List<String> matchedKeywords;

    public BugTriageResponse() {
    }

    public BugTriageResponse(
            BugCategory category,
            Priority priority,
            Severity severity,
            String explanation,
            List<String> matchedKeywords) {
        this.category = category;
        this.priority = priority;
        this.severity = severity;
        this.explanation = explanation;
        this.matchedKeywords = matchedKeywords;
    }

    public BugCategory getCategory() {
        return category;
    }

    public void setCategory(BugCategory category) {
        this.category = category;
    }

    public Priority getPriority() {
        return priority;
    }

    public void setPriority(Priority priority) {
        this.priority = priority;
    }

    public Severity getSeverity() {
        return severity;
    }

    public void setSeverity(Severity severity) {
        this.severity = severity;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public List<String> getMatchedKeywords() {
        return matchedKeywords;
    }

    public void setMatchedKeywords(List<String> matchedKeywords) {
        this.matchedKeywords = matchedKeywords;
    }
}
