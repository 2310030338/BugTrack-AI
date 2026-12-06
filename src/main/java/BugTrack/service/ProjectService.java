package BugTrack.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import BugTrack.dto.ProjectRequest;
import BugTrack.exception.ResourceNotFoundException;
import BugTrack.model.Project;
import BugTrack.model.User;
import BugTrack.repository.ProjectRepository;
import BugTrack.repository.UserRepository;

@Service
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    public ProjectService(ProjectRepository projectRepository, UserRepository userRepository) {
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
    }

    public List<Project> getAllProjects() {
        return projectRepository.findAll();
    }

    public List<Project> getProjectsByTeamLeadId(Long teamLeadId) {
        if (teamLeadId == null) {
            return List.of();
        }
        return projectRepository.findByTeamLeadId(teamLeadId);
    }

    public Optional<Project> getProjectById(Long id) {
        return projectRepository.findById(id);
    }

    public Project createProject(Project project) {
        if (project == null) {
            throw new IllegalArgumentException("Project must not be null");
        }
        if (project.getTeamLead() != null && project.getTeamLead().getId() != null) {
            project.setTeamLead(resolveTeamLead(project.getTeamLead().getId()));
        }
        return projectRepository.save(project);
    }

    public Project createProject(ProjectRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Project request must not be null");
        }
        User teamLead = resolveTeamLead(request.getTeamLeadId());
        String description = request.getDescription() != null ? request.getDescription().trim() : null;
        Project project = new Project(request.getName().trim(), description, teamLead);
        return projectRepository.save(project);
    }

    public Project updateProject(Long id, ProjectRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Project update request must not be null");
        }
        Project existing = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + id));

        existing.setName(request.getName().trim());
        existing.setDescription(request.getDescription() != null ? request.getDescription().trim() : null);
        existing.setTeamLead(resolveTeamLead(request.getTeamLeadId()));

        return projectRepository.save(existing);
    }

    public void deleteProject(Long id) {
        if (!projectRepository.existsById(id)) {
            throw new ResourceNotFoundException("Project not found with id: " + id);
        }
        projectRepository.deleteById(id);
    }

    private User resolveTeamLead(Long teamLeadId) {
        if (teamLeadId == null) {
            return null;
        }
        return userRepository.findById(teamLeadId)
                .orElseThrow(() -> new ResourceNotFoundException("Team lead not found with id: " + teamLeadId));
    }
}

