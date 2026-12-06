package BugTrack.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import BugTrack.model.Comment;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    List<Comment> findByBugIdOrderByCreatedAtAsc(Long bugId);
}
