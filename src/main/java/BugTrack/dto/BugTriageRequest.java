package BugTrack.dto;

/**
 * Request payload for generating rule-based Smart Bug Triage suggestions.
 */
public class BugTriageRequest {

    private String title;
    private String description;

    public BugTriageRequest() {
    }

    public BugTriageRequest(String title, String description) {
        this.title = title;
        this.description = description;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
