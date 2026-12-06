package BugTrack.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

import BugTrack.exception.ResourceNotFoundException;
import BugTrack.model.Bug;
import BugTrack.model.Comment;
import BugTrack.model.Project;
import BugTrack.model.Role;
import BugTrack.model.User;
import BugTrack.repository.BugRepository;
import BugTrack.repository.CommentRepository;
import BugTrack.repository.ProjectRepository;
import BugTrack.repository.UserRepository;

/**
 * Backend authorization helper enforcing role- and ownership-based access rules.
 */
@Component("access")
public class AccessControlService {

    private final ProjectRepository projectRepository;
    private final BugRepository bugRepository;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;

    public AccessControlService(
            ProjectRepository projectRepository,
            BugRepository bugRepository,
            CommentRepository commentRepository,
            UserRepository userRepository) {
        this.projectRepository = projectRepository;
        this.bugRepository = bugRepository;
        this.commentRepository = commentRepository;
        this.userRepository = userRepository;
    }

    public boolean isAdmin(Authentication authentication) {
        return hasAuthority(authentication, "ROLE_" + Role.ADMIN.name());
    }

    public boolean isTeamLead(Authentication authentication) {
        return hasAuthority(authentication, "ROLE_" + Role.TEAM_LEAD.name());
    }

    public boolean isDeveloper(Authentication authentication) {
        return hasAuthority(authentication, "ROLE_" + Role.DEVELOPER.name());
    }

    public Long getCurrentUserId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof BugTrackUserPrincipal userPrincipal) {
            return userPrincipal.getId();
        }
        String email = authentication.getName();
        if (email == null || email.isBlank()) {
            return null;
        }
        return userRepository.findByEmailIgnoreCase(email)
                .map(User::getId)
                .orElse(null);
    }

    public boolean canAccessProject(Long projectId, Authentication authentication) {
        if (isAdmin(authentication)) {
            return true;
        }
        if (!isTeamLead(authentication) || projectId == null) {
            return false;
        }
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));
        return isProjectTeamLead(project, getCurrentUserId(authentication));
    }

    public boolean canManageProject(Long projectId, Long requestedTeamLeadId, Authentication authentication) {
        if (isAdmin(authentication)) {
            return true;
        }
        if (!isTeamLead(authentication) || projectId == null) {
            return false;
        }
        Long currentUserId = getCurrentUserId(authentication);
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));
        if (!isProjectTeamLead(project, currentUserId)) {
            return false;
        }
        return requestedTeamLeadId == null || requestedTeamLeadId.equals(currentUserId);
    }

    public boolean canViewBug(Long bugId, Authentication authentication) {
        if (isAdmin(authentication)) {
            return true;
        }
        Long currentUserId = getCurrentUserId(authentication);
        if (currentUserId == null || bugId == null) {
            return false;
        }
        Bug bug = bugRepository.findById(bugId)
                .orElseThrow(() -> new ResourceNotFoundException("Bug not found with id: " + bugId));
        if (isTeamLead(authentication)) {
            return isProjectTeamLead(bug.getProject(), currentUserId);
        }
        if (isDeveloper(authentication)) {
            return bug.getAssignedTo() != null && currentUserId.equals(bug.getAssignedTo().getId());
        }
        return false;
    }

    public boolean canCreateBugInProject(Long projectId, Authentication authentication) {
        if (isAdmin(authentication)) {
            return true;
        }
        if (!isTeamLead(authentication)) {
            return false;
        }
        if (projectId == null) {
            return true;
        }
        return canAccessProject(projectId, authentication);
    }

    public boolean canManageBug(Long bugId, Long targetProjectId, Authentication authentication) {
        if (isAdmin(authentication)) {
            return true;
        }
        if (!isTeamLead(authentication) || bugId == null) {
            return false;
        }
        Long currentUserId = getCurrentUserId(authentication);
        Bug bug = bugRepository.findById(bugId)
                .orElseThrow(() -> new ResourceNotFoundException("Bug not found with id: " + bugId));
        if (!isProjectTeamLead(bug.getProject(), currentUserId)) {
            return false;
        }
        if (targetProjectId != null && !targetProjectId.equals(bug.getProject().getId())) {
            Project targetProject = projectRepository.findById(targetProjectId)
                    .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + targetProjectId));
            return isProjectTeamLead(targetProject, currentUserId);
        }
        return true;
    }

    public boolean canUpdateBugStatus(Long bugId, Authentication authentication) {
        return canViewBug(bugId, authentication);
    }

    public boolean canAccessBugComments(Long bugId, Authentication authentication) {
        return canViewBug(bugId, authentication);
    }

    public boolean canCreateCommentOnBug(Long bugId, Long requestedUserId, Authentication authentication) {
        if (!canViewBug(bugId, authentication)) {
            return false;
        }
        if (isAdmin(authentication)) {
            return true;
        }
        Long currentUserId = getCurrentUserId(authentication);
        return currentUserId != null && (requestedUserId == null || currentUserId.equals(requestedUserId));
    }

    public boolean canDeleteComment(Long commentId, Authentication authentication) {
        if (isAdmin(authentication)) {
            return true;
        }
        Long currentUserId = getCurrentUserId(authentication);
        if (currentUserId == null || commentId == null) {
            return false;
        }
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new ResourceNotFoundException("Comment not found with id: " + commentId));
        if (comment.getUser() != null && currentUserId.equals(comment.getUser().getId())) {
            return true;
        }
        return isTeamLead(authentication)
                && comment.getBug() != null
                && isProjectTeamLead(comment.getBug().getProject(), currentUserId);
    }

    private boolean isProjectTeamLead(Project project, Long userId) {
        return project != null
                && userId != null
                && project.getTeamLead() != null
                && userId.equals(project.getTeamLead().getId());
    }

    private boolean hasAuthority(Authentication authentication, String authority) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return false;
        }
        for (GrantedAuthority granted : authentication.getAuthorities()) {
            if (authority.equals(granted.getAuthority())) {
                return true;
            }
        }
        return false;
    }
}
