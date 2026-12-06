package BugTrack.service;

import java.util.List;

import org.springframework.stereotype.Service;

import BugTrack.exception.ResourceNotFoundException;
import BugTrack.model.Bug;
import BugTrack.model.Comment;
import BugTrack.model.User;
import BugTrack.repository.BugRepository;
import BugTrack.repository.CommentRepository;
import BugTrack.repository.UserRepository;

@Service
public class CommentService {

    private final CommentRepository commentRepository;
    private final BugRepository bugRepository;
    private final UserRepository userRepository;

    public CommentService(
            CommentRepository commentRepository,
            BugRepository bugRepository,
            UserRepository userRepository) {
        this.commentRepository = commentRepository;
        this.bugRepository = bugRepository;
        this.userRepository = userRepository;
    }

    public List<Comment> getAllComments() {
        return commentRepository.findAll();
    }

    public Comment createComment(Comment comment) {
        if (comment == null) {
            throw new IllegalArgumentException("Comment must not be null");
        }
        if (comment.getContent() == null || comment.getContent().isBlank()) {
            throw new IllegalArgumentException("Comment content is required");
        }
        if (comment.getBug() == null) {
            throw new IllegalArgumentException("Comment bug is required");
        }
        if (comment.getUser() == null) {
            throw new IllegalArgumentException("Comment user is required");
        }
        if (comment.getBug().getId() != null) {
            Long bugId = comment.getBug().getId();
            Bug bug = bugRepository.findById(bugId)
                    .orElseThrow(() -> new ResourceNotFoundException("Bug not found with id: " + bugId));
            comment.setBug(bug);
        }
        if (comment.getUser().getId() != null) {
            Long userId = comment.getUser().getId();
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
            comment.setUser(user);
        }
        comment.setContent(comment.getContent().trim());
        return commentRepository.save(comment);
    }

    public Comment createComment(Long bugId, Long userId, String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Comment content is required");
        }
        Bug bug = bugRepository.findById(bugId)
                .orElseThrow(() -> new ResourceNotFoundException("Bug not found with id: " + bugId));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        return commentRepository.save(new Comment(content.trim(), user, bug));
    }

    public void deleteComment(Long id) {
        if (!commentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Comment not found with id: " + id);
        }
        commentRepository.deleteById(id);
    }

    public List<Comment> getCommentsByBugId(Long bugId) {
        if (!bugRepository.existsById(bugId)) {
            throw new ResourceNotFoundException("Bug not found with id: " + bugId);
        }
        return commentRepository.findByBugIdOrderByCreatedAtAsc(bugId);
    }
}

