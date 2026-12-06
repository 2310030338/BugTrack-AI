package BugTrack.controller;

import java.util.Arrays;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import BugTrack.dto.BugUpdateRequest;
import BugTrack.exception.ResourceNotFoundException;
import BugTrack.model.Bug;
import BugTrack.model.BugStatus;
import BugTrack.model.Priority;
import BugTrack.model.Severity;
import BugTrack.model.User;
import BugTrack.security.AccessControlService;
import BugTrack.service.BugService;
import BugTrack.service.UserService;
import jakarta.validation.Valid;
import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/api/bugs")
public class BugController {

    private final BugService bugService;
    private final UserService userService;
    private final AccessControlService accessControlService;

    public BugController(
            BugService bugService,
            UserService userService,
            AccessControlService accessControlService) {
        this.bugService = bugService;
        this.userService = userService;
        this.accessControlService = accessControlService;
    }

    @GetMapping
    public List<Bug> getAllBugs(
            @RequestParam(required = false) BugStatus status,
            @RequestParam(required = false) Priority priority,
            @RequestParam(required = false) Severity severity,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) Long assignedToId,
            @RequestParam(required = false) Long reportedById,
            Authentication authentication) {
        if (accessControlService.isAdmin(authentication)) {
            return bugService.filterBugs(status, priority, severity, projectId, assignedToId, reportedById);
        }
        Long currentUserId = accessControlService.getCurrentUserId(authentication);
        if (currentUserId == null) {
            throw new AccessDeniedException("Unable to resolve current user");
        }
        if (accessControlService.isTeamLead(authentication)) {
            if (projectId != null && !accessControlService.canAccessProject(projectId, authentication)) {
                throw new AccessDeniedException("You do not have permission to view bugs for this project");
            }
            return bugService.filterBugsForTeamLead(
                    status, priority, severity, projectId, assignedToId, reportedById, currentUserId);
        }
        if (accessControlService.isDeveloper(authentication)) {
            if (assignedToId != null && !assignedToId.equals(currentUserId)) {
                throw new AccessDeniedException("Developers can only view bugs assigned to themselves");
            }
            return bugService.filterBugs(status, priority, severity, projectId, currentUserId, reportedById);
        }
        throw new AccessDeniedException("You do not have permission to view bugs");
    }

    @GetMapping("/{id}")
    @PreAuthorize("@access.canViewBug(#id, authentication)")
    public ResponseEntity<Bug> getBugById(@PathVariable Long id) {
        Bug bug = bugService.getBugById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bug not found with id: " + id));
        return ResponseEntity.ok(bug);
    }

    @PostMapping
    @PreAuthorize("@access.canCreateBugInProject(#bug.project != null ? #bug.project.id : null, authentication)")
    public ResponseEntity<Bug> createBug(@Valid @RequestBody Bug bug) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bugService.createBug(bug));
    }

    @PutMapping("/{id}")
    @PreAuthorize("@access.canManageBug(#id, #request.projectId, authentication)")
    public ResponseEntity<Bug> updateBug(
            @PathVariable Long id,
            @Valid @RequestBody BugUpdateRequest request) {
        return ResponseEntity.ok(bugService.updateBug(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@access.canManageBug(#id, null, authentication)")
    public ResponseEntity<String> deleteBug(@PathVariable Long id) {
        bugService.deleteBug(id);
        return ResponseEntity.ok("Bug deleted successfully");
    }

    @PutMapping("/{bugId}/assign/{developerId}")
    @PreAuthorize("@access.canManageBug(#bugId, null, authentication)")
    public Bug assignBug(@PathVariable Long bugId, @PathVariable Long developerId) {
        User developer = userService.getUserById(developerId)
                .orElseThrow(() -> new ResourceNotFoundException("Developer not found with id: " + developerId));
        return bugService.assignBug(bugId, developer);
    }

    @RequestMapping(value = "/{bugId}/status", method = {RequestMethod.PUT, RequestMethod.PATCH})
    @PreAuthorize("@access.canUpdateBugStatus(#bugId, authentication)")
    public Bug updateBugStatus(
            @PathVariable Long bugId,
            @RequestParam(required = false) BugStatus status,
            @RequestBody(required = false) JsonNode body) {
        BugStatus targetStatus = extractStatus(status, body);
        return bugService.updateBugStatus(bugId, targetStatus);
    }

    private BugStatus extractStatus(BugStatus queryStatus, JsonNode body) {
        if (body != null && !body.isNull()) {
            if (body.isObject()) {
                JsonNode statusNode = body.get("status");
                if (statusNode == null || statusNode.isNull()) {
                    throw new IllegalArgumentException("Field 'status' is required");
                }
                if (!statusNode.isString()) {
                    throw new IllegalArgumentException("Field 'status' must be a valid status string");
                }
                return parseStatus(statusNode.asString());
            }
            if (body.isString()) {
                return parseStatus(body.asString());
            }
            throw new IllegalArgumentException("Invalid status request body");
        }
        if (queryStatus != null) {
            return queryStatus;
        }
        throw new IllegalArgumentException("Bug status is required");
    }

    private BugStatus parseStatus(String rawStatus) {
        if (rawStatus == null || rawStatus.isBlank()) {
            throw new IllegalArgumentException("Bug status must not be blank");
        }
        try {
            return BugStatus.valueOf(rawStatus.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Invalid bug status: " + rawStatus + ". Allowed values: " + Arrays.toString(BugStatus.values()));
        }
    }
}
