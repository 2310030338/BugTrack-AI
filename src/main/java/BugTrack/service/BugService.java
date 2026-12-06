package BugTrack.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import BugTrack.dto.BugUpdateRequest;
import BugTrack.exception.ResourceNotFoundException;
import BugTrack.model.Bug;
import BugTrack.model.BugStatus;
import BugTrack.model.Priority;
import BugTrack.model.Project;
import BugTrack.model.Severity;
import BugTrack.model.User;
import BugTrack.repository.BugRepository;
import BugTrack.repository.BugSpecification;
import BugTrack.repository.ProjectRepository;
import BugTrack.repository.UserRepository;

@Service
public class BugService {

    private final BugRepository bugRepository;
    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;

    public BugService(BugRepository bugRepository, UserRepository userRepository, ProjectRepository projectRepository) {
        this.bugRepository = bugRepository;
        this.userRepository = userRepository;
        this.projectRepository = projectRepository;
    }

    public List<Bug> getAllBugs() {
        return bugRepository.findAll();
    }

    public List<Bug> filterBugs(
            BugStatus status,
            Priority priority,
            Severity severity,
            Long projectId,
            Long assignedToId,
            Long reportedById) {
        if (status == null && priority == null && severity == null
                && projectId == null && assignedToId == null && reportedById == null) {
            return bugRepository.findAll();
        }
        return bugRepository.findAll(
                BugSpecification.filterBy(status, priority, severity, projectId, assignedToId, reportedById));
    }

    public List<Bug> filterBugsForTeamLead(
            BugStatus status,
            Priority priority,
            Severity severity,
            Long projectId,
            Long assignedToId,
            Long reportedById,
            Long teamLeadId) {
        return bugRepository.findAll(
                BugSpecification.filterBy(
                        status, priority, severity, projectId, assignedToId, reportedById, teamLeadId));
    }

    public Optional<Bug> getBugById(Long id) {
        return bugRepository.findById(id);
    }

    public Bug createBug(Bug bug) {
        if (bug == null) {
            throw new IllegalArgumentException("Bug must not be null");
        }
        if (bug.getReportedBy() != null && bug.getReportedBy().getId() != null) {
            Long reporterId = bug.getReportedBy().getId();
            User reporter = userRepository.findById(reporterId)
                    .orElseThrow(() -> new ResourceNotFoundException("Reporter not found with id: " + reporterId));
            bug.setReportedBy(reporter);
        }
        if (bug.getProject() != null && bug.getProject().getId() != null) {
            Long projectId = bug.getProject().getId();
            Project project = projectRepository.findById(projectId)
                    .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));
            bug.setProject(project);
        }
        if (bug.getAssignedTo() != null && bug.getAssignedTo().getId() != null) {
            Long assigneeId = bug.getAssignedTo().getId();
            User assignee = userRepository.findById(assigneeId)
                    .orElseThrow(() -> new ResourceNotFoundException("Assignee not found with id: " + assigneeId));
            bug.setAssignedTo(assignee);
        }
        if (bug.getStatus() == null) {
            bug.setStatus(BugStatus.OPEN);
        }
        return bugRepository.save(bug);
    }

    public Bug updateBug(Long id, BugUpdateRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Bug update request must not be null");
        }
        Bug existing = bugRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bug not found with id: " + id));

        existing.setTitle(request.getTitle().trim());
        existing.setDescription(request.getDescription().trim());
        existing.setCategory(request.getCategory());
        existing.setPriority(request.getPriority());
        existing.setSeverity(request.getSeverity());

        if (request.getProjectId() != null) {
            Project project = projectRepository.findById(request.getProjectId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Project not found with id: " + request.getProjectId()));
            existing.setProject(project);
        }

        if (request.getAssignedToId() != null) {
            User assignee = userRepository.findById(request.getAssignedToId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Assignee not found with id: " + request.getAssignedToId()));
            existing.setAssignedTo(assignee);
        } else {
            existing.setAssignedTo(null);
        }

        return bugRepository.save(existing);
    }

    public void deleteBug(Long id) {
        if (!bugRepository.existsById(id)) {
            throw new ResourceNotFoundException("Bug not found with id: " + id);
        }
        bugRepository.deleteById(id);
    }

    public Bug assignBug(Long bugId, User developer) {
        if (developer == null) {
            throw new IllegalArgumentException("Developer must not be null");
        }
        Bug bug = bugRepository.findById(bugId)
                .orElseThrow(() -> new ResourceNotFoundException("Bug not found with id: " + bugId));
        bug.setAssignedTo(developer);
        return bugRepository.save(bug);
    }

    public Bug updateBugStatus(Long bugId, BugStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Bug status must not be null");
        }
        Bug bug = bugRepository.findById(bugId)
                .orElseThrow(() -> new ResourceNotFoundException("Bug not found with id: " + bugId));
        bug.setStatus(status);
        return bugRepository.save(bug);
    }
}

