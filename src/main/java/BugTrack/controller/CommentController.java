package BugTrack.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import BugTrack.dto.CommentCreateRequest;
import BugTrack.model.Comment;
import BugTrack.service.CommentService;
import jakarta.validation.Valid;

@RestController
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    @GetMapping("/api/comments")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Comment> getAllComments() {
        return commentService.getAllComments();
    }

    @PostMapping("/api/comments")
    @PreAuthorize("@access.canCreateCommentOnBug(#comment.bug != null ? #comment.bug.id : null, #comment.user != null ? #comment.user.id : null, authentication)")
    public ResponseEntity<Comment> createComment(@Valid @RequestBody Comment comment) {
        return ResponseEntity.status(HttpStatus.CREATED).body(commentService.createComment(comment));
    }

    @GetMapping("/api/bugs/{bugId}/comments")
    @PreAuthorize("@access.canAccessBugComments(#bugId, authentication)")
    public List<Comment> getCommentsByBugId(@PathVariable Long bugId) {
        return commentService.getCommentsByBugId(bugId);
    }

    @PostMapping("/api/bugs/{bugId}/comments")
    @PreAuthorize("@access.canCreateCommentOnBug(#bugId, #request.userId, authentication)")
    public ResponseEntity<Comment> createCommentForBug(
            @PathVariable Long bugId,
            @Valid @RequestBody CommentCreateRequest request) {
        Comment created = commentService.createComment(bugId, request.getUserId(), request.getContent());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/api/comments/{id}")
    @PreAuthorize("@access.canDeleteComment(#id, authentication)")
    public ResponseEntity<String> deleteComment(@PathVariable Long id) {
        commentService.deleteComment(id);
        return ResponseEntity.ok("Comment deleted successfully");
    }
}
