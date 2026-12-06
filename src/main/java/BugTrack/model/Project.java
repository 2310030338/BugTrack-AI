package BugTrack.model;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Entity representing a project in the BugTrack AI system.
 * Mapped to the "projects" table.
 */
@Entity
@Table(name = "projects")
public class Project {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Project name is required")
    @Column(nullable = false)
    private String name;

    @Size(max = 1000, message = "Project description must not exceed 1000 characters")
    @Column(length = 1000)
    private String description;

    @ManyToOne
    @JoinColumn(name = "team_lead_id")
    private User teamLead;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    // Default constructor required by JPA
    public Project() {
    }

    // Parameterized constructor without teamLead
    public Project(String name, String description) {
        this.name = name;
        this.description = description;
    }

    // Parameterized constructor with teamLead
    public Project(String name, String description, User teamLead) {
        this.name = name;
        this.description = description;
        this.teamLead = teamLead;
    }

    // Automatically set createdAt timestamp before persisting
    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    // Getters and Setters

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

    public User getTeamLead() {
        return teamLead;
    }

    public void setTeamLead(User teamLead) {
        this.teamLead = teamLead;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
