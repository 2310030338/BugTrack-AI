package BugTrack.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import BugTrack.dto.ProjectRequest;
import BugTrack.exception.ResourceNotFoundException;
import BugTrack.model.Project;
import BugTrack.model.Role;
import BugTrack.model.User;
import BugTrack.repository.ProjectRepository;
import BugTrack.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ProjectService projectService;

    @Test
    void createProject_resolvesTeamLead() {
        User lead = new User("Lead", "lead@example.com", "hash", Role.TEAM_LEAD);
        lead.setId(5L);

        when(userRepository.findById(5L)).thenReturn(Optional.of(lead));
        when(projectRepository.save(any(Project.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProjectRequest request = new ProjectRequest("  BugTrack Core  ", "  Main backend  ", 5L);
        Project created = projectService.createProject(request);

        assertEquals("BugTrack Core", created.getName());
        assertEquals("Main backend", created.getDescription());
        assertEquals(lead, created.getTeamLead());
    }

    @Test
    void createProject_throwsWhenTeamLeadMissing() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        ProjectRequest request = new ProjectRequest("BugTrack", "Desc", 99L);
        assertThrows(ResourceNotFoundException.class, () -> projectService.createProject(request));
    }

    @Test
    void updateProject_updatesFieldsAndAllowsClearingTeamLead() {
        Project existing = new Project("Old Name", "Old Desc");
        existing.setId(1L);

        when(projectRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(projectRepository.save(any(Project.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProjectRequest request = new ProjectRequest("New Name", "New Desc", null);
        Project updated = projectService.updateProject(1L, request);

        assertEquals("New Name", updated.getName());
        assertEquals("New Desc", updated.getDescription());
        assertNull(updated.getTeamLead());
    }

    @Test
    void deleteProject_throwsWhenMissingAndDeletesWhenPresent() {
        when(projectRepository.existsById(404L)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> projectService.deleteProject(404L));

        when(projectRepository.existsById(1L)).thenReturn(true);
        projectService.deleteProject(1L);
        verify(projectRepository).deleteById(1L);
    }
}
