package BugTrack.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.jpa.domain.Specification;

import BugTrack.dto.BugUpdateRequest;
import BugTrack.exception.ResourceNotFoundException;
import BugTrack.model.Bug;
import BugTrack.model.BugCategory;
import BugTrack.model.BugStatus;
import BugTrack.model.Priority;
import BugTrack.model.Project;
import BugTrack.model.Role;
import BugTrack.model.Severity;
import BugTrack.model.User;
import BugTrack.repository.BugRepository;
import BugTrack.repository.ProjectRepository;
import BugTrack.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class BugServiceTest {

    @Mock
    private BugRepository bugRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProjectRepository projectRepository;

    @InjectMocks
    private BugService bugService;

    @Test
    void updateBugStatus_updatesAndSavesStatus() {
        Bug bug = new Bug();
        bug.setId(1L);
        bug.setStatus(BugStatus.OPEN);

        when(bugRepository.findById(1L)).thenReturn(Optional.of(bug));
        when(bugRepository.save(any(Bug.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Bug updated = bugService.updateBugStatus(1L, BugStatus.IN_PROGRESS);

        assertEquals(BugStatus.IN_PROGRESS, updated.getStatus());
        verify(bugRepository).save(bug);
    }

    @Test
    void updateBugStatus_throwsWhenStatusIsNull() {
        assertThrows(IllegalArgumentException.class, () -> bugService.updateBugStatus(1L, null));
    }

    @Test
    void updateBugStatus_throwsWhenBugNotFound() {
        when(bugRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> bugService.updateBugStatus(99L, BugStatus.FIXED));
    }

    @Test
    void createBug_resolvesReporterAndProjectAndDefaultsStatus() {
        User reporter = new User("Alice", "alice@example.com", "secret", Role.TEAM_LEAD);
        reporter.setId(10L);
        Project project = new Project("BugTrack", "Core app");
        project.setId(20L);

        Bug input = new Bug();
        input.setTitle("Crash on login");
        input.setDescription("NullPointerException on submit");
        input.setStatus(null);
        User reporterRef = new User();
        reporterRef.setId(10L);
        input.setReportedBy(reporterRef);
        Project projectRef = new Project();
        projectRef.setId(20L);
        input.setProject(projectRef);

        when(userRepository.findById(10L)).thenReturn(Optional.of(reporter));
        when(projectRepository.findById(20L)).thenReturn(Optional.of(project));
        when(bugRepository.save(any(Bug.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Bug created = bugService.createBug(input);

        assertEquals(BugStatus.OPEN, created.getStatus());
        assertEquals("Alice", created.getReportedBy().getFullName());
        assertEquals("BugTrack", created.getProject().getName());
    }

    @Test
    void updateBug_updatesEditableFieldsAndPreservesReporterAndCreatedAt() {
        User reporter = new User("Alice", "alice@example.com", "secret", Role.TEAM_LEAD);
        reporter.setId(10L);
        User newAssignee = new User("Bob", "bob@example.com", "secret", Role.DEVELOPER);
        newAssignee.setId(2L);
        Project oldProject = new Project("Old Project", "Old");
        oldProject.setId(1L);
        Project newProject = new Project("New Project", "New");
        newProject.setId(3L);
        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 1, 10, 0);

        Bug existing = new Bug();
        existing.setId(5L);
        existing.setTitle("Old title");
        existing.setDescription("Old desc");
        existing.setStatus(BugStatus.IN_PROGRESS);
        existing.setReportedBy(reporter);
        existing.setProject(oldProject);
        existing.setCreatedAt(createdAt);

        BugUpdateRequest request = new BugUpdateRequest(
                "  Updated title  ",
                "  Updated description  ",
                BugCategory.API,
                Priority.HIGH,
                Severity.CRITICAL,
                3L,
                2L);

        when(bugRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(projectRepository.findById(3L)).thenReturn(Optional.of(newProject));
        when(userRepository.findById(2L)).thenReturn(Optional.of(newAssignee));
        when(bugRepository.save(any(Bug.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Bug updated = bugService.updateBug(5L, request);

        assertEquals("Updated title", updated.getTitle());
        assertEquals("Updated description", updated.getDescription());
        assertEquals(BugCategory.API, updated.getCategory());
        assertEquals(Priority.HIGH, updated.getPriority());
        assertEquals(Severity.CRITICAL, updated.getSeverity());
        assertSame(newProject, updated.getProject());
        assertSame(newAssignee, updated.getAssignedTo());
        assertSame(reporter, updated.getReportedBy());
        assertEquals(createdAt, updated.getCreatedAt());
        assertEquals(BugStatus.IN_PROGRESS, updated.getStatus());
    }

    @Test
    void updateBug_throwsWhenMissingBugProjectOrAssigneeAndClearsAssigneeWhenNull() {
        when(bugRepository.findById(404L)).thenReturn(Optional.empty());
        BugUpdateRequest req = new BugUpdateRequest("Title", "Desc", null, null, null, 1L, null);
        assertThrows(ResourceNotFoundException.class, () -> bugService.updateBug(404L, req));

        Bug existing = new Bug();
        existing.setId(1L);
        existing.setAssignedTo(new User());
        when(bugRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(projectRepository.findById(99L)).thenReturn(Optional.empty());
        BugUpdateRequest badProjectReq = new BugUpdateRequest("Title", "Desc", null, null, null, 99L, null);
        assertThrows(ResourceNotFoundException.class, () -> bugService.updateBug(1L, badProjectReq));

        when(bugRepository.save(any(Bug.class))).thenAnswer(invocation -> invocation.getArgument(0));
        BugUpdateRequest clearAssigneeReq = new BugUpdateRequest("Title", "Desc", null, null, null, null, null);
        Bug updated = bugService.updateBug(1L, clearAssigneeReq);
        assertNull(updated.getAssignedTo());
    }

    @Test
    @SuppressWarnings("unchecked")
    void filterBugs_usesFindAllWithoutFiltersAndSpecificationWithFilters() {
        Bug b1 = new Bug();
        b1.setId(1L);

        when(bugRepository.findAll()).thenReturn(List.of(b1));
        List<Bug> all = bugService.filterBugs(null, null, null, null, null, null);
        assertEquals(1, all.size());
        verify(bugRepository).findAll();
        verify(bugRepository, never()).findAll(any(Specification.class));

        when(bugRepository.findAll(any(Specification.class))).thenReturn(List.of(b1));
        List<Bug> filtered = bugService.filterBugs(BugStatus.OPEN, Priority.HIGH, null, 1L, null, null);
        assertEquals(1, filtered.size());
        verify(bugRepository).findAll(any(Specification.class));
    }
}
