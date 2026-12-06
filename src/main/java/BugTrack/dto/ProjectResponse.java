package BugTrack.dto;

import java.time.LocalDateTime;

import BugTrack.model.Project;

/**
 * Public representation of a project with safe team lead details.
 */
public class ProjectResponse {

    private Long id;
    private String name;
    private String description;
    private UserResponse teamLead;
    private LocalDateTime createdAt;

    public ProjectResponse() {
    }

    public ProjectResponse(Long id, String name, String description, UserResponse teamLead, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.teamLead = teamLead;
        this.createdAt = createdAt;
    }

    public static ProjectResponse from(Project project) {
        if (project == null) {
            return null;
        }
        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                UserResponse.from(project.getTeamLead()),
                project.getCreatedAt());
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public UserResponse getTeamLead() {
        return teamLead;
    }

    public void setTeamLead(UserResponse teamLead) {
        this.teamLead = teamLead;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
