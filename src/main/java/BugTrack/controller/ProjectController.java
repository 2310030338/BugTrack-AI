package BugTrack.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import BugTrack.dto.ProjectRequest;
import BugTrack.dto.ProjectResponse;
import BugTrack.exception.ResourceNotFoundException;
import BugTrack.model.Project;
import BugTrack.security.AccessControlService;
import BugTrack.service.ProjectService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {

    private final ProjectService projectService;
    private final AccessControlService accessControlService;

    public ProjectController(ProjectService projectService, AccessControlService accessControlService) {
        this.projectService = projectService;
        this.accessControlService = accessControlService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'TEAM_LEAD')")
    public List<ProjectResponse> getAllProjects(Authentication authentication) {
        List<Project> projects = accessControlService.isAdmin(authentication)
                ? projectService.getAllProjects()
                : projectService.getProjectsByTeamLeadId(accessControlService.getCurrentUserId(authentication));
        return projects.stream()
                .map(ProjectResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("@access.canAccessProject(#id, authentication)")
    public ResponseEntity<ProjectResponse> getProjectById(@PathVariable Long id) {
        Project project = projectService.getProjectById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));
        return ResponseEntity.ok(ProjectResponse.from(project));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ProjectResponse> createProject(@Valid @RequestBody ProjectRequest request) {
        Project created = projectService.createProject(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ProjectResponse.from(created));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@access.canManageProject(#id, #request.teamLeadId, authentication)")
    public ResponseEntity<ProjectResponse> updateProject(
            @PathVariable Long id,
            @Valid @RequestBody ProjectRequest request) {
        Project updated = projectService.updateProject(id, request);
        return ResponseEntity.ok(ProjectResponse.from(updated));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> deleteProject(@PathVariable Long id) {
        projectService.deleteProject(id);
        return ResponseEntity.ok("Project deleted successfully");
    }
}
