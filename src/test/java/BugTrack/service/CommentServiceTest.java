package BugTrack.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import BugTrack.exception.ResourceNotFoundException;
import BugTrack.model.Bug;
import BugTrack.model.Comment;
import BugTrack.model.Role;
import BugTrack.model.User;
import BugTrack.repository.BugRepository;
import BugTrack.repository.CommentRepository;
import BugTrack.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private BugRepository bugRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CommentService commentService;

    @Test
    void createComment_withIds_savesManagedEntities() {
        Bug bug = new Bug();
        bug.setId(1L);
        User user = new User("Bob", "bob@example.com", "secret", Role.DEVELOPER);
        user.setId(2L);

        when(bugRepository.findById(1L)).thenReturn(Optional.of(bug));
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        when(commentRepository.save(any(Comment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Comment saved = commentService.createComment(1L, 2L, "  Investigating root cause  ");

        assertEquals("Investigating root cause", saved.getContent());
        assertEquals(bug, saved.getBug());
        assertEquals(user, saved.getUser());
    }

    @Test
    void getCommentsByBugId_queriesRepositoryOrdered() {
        Bug bug = new Bug();
        bug.setId(5L);
        User user = new User("Bob", "bob@example.com", "secret", Role.DEVELOPER);
        Comment c1 = new Comment("First", user, bug);
        Comment c2 = new Comment("Second", user, bug);

        when(bugRepository.existsById(5L)).thenReturn(true);
        when(commentRepository.findByBugIdOrderByCreatedAtAsc(5L)).thenReturn(List.of(c1, c2));

        List<Comment> results = commentService.getCommentsByBugId(5L);

        assertEquals(2, results.size());
        assertEquals("First", results.get(0).getContent());
        verify(commentRepository).findByBugIdOrderByCreatedAtAsc(5L);
    }

    @Test
    void deleteComment_deletesExistingAndThrowsWhenMissing() {
        when(commentRepository.existsById(3L)).thenReturn(true);
        commentService.deleteComment(3L);
        verify(commentRepository).deleteById(3L);

        when(commentRepository.existsById(99L)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> commentService.deleteComment(99L));
    }
}
