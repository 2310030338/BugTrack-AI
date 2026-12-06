package BugTrack.dto;

import BugTrack.model.BugCategory;
import BugTrack.model.Priority;
import BugTrack.model.Severity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for updating an existing bug's editable fields.
 */
public class BugUpdateRequest {

    @NotBlank(message = "Bug title is required")
    @Size(max = 200, message = "Bug title must not exceed 200 characters")
    private String title;

    @NotBlank(message = "Bug description is required")
    @Size(max = 2000, message = "Bug description must not exceed 2000 characters")
    private String description;

    private BugCategory category;
    private Priority priority;
    private Severity severity;
    private Long projectId;
    private Long assignedToId;

    public BugUpdateRequest() {
    }

    public BugUpdateRequest(
            String title,
            String description,
            BugCategory category,
            Priority priority,
            Severity severity,
            Long projectId,
            Long assignedToId) {
        this.title = title;
        this.description = description;
        this.category = category;
        this.priority = priority;
        this.severity = severity;
        this.projectId = projectId;
        this.assignedToId = assignedToId;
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

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public Long getAssignedToId() {
        return assignedToId;
    }

    public void setAssignedToId(Long assignedToId) {
        this.assignedToId = assignedToId;
    }
}
