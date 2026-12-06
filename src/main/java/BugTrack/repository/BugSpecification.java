package BugTrack.repository;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import BugTrack.model.Bug;
import BugTrack.model.BugStatus;
import BugTrack.model.Priority;
import BugTrack.model.Severity;
import jakarta.persistence.criteria.Predicate;

/**
 * Dynamic JPA Specifications for filtering {@link Bug} entities.
 */
public final class BugSpecification {

    private BugSpecification() {
    }

    public static Specification<Bug> filterBy(
            BugStatus status,
            Priority priority,
            Severity severity,
            Long projectId,
            Long assignedToId,
            Long reportedById) {
        return filterBy(status, priority, severity, projectId, assignedToId, reportedById, null);
    }

    public static Specification<Bug> filterBy(
            BugStatus status,
            Priority priority,
            Severity severity,
            Long projectId,
            Long assignedToId,
            Long reportedById,
            Long teamLeadId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (priority != null) {
                predicates.add(cb.equal(root.get("priority"), priority));
            }
            if (severity != null) {
                predicates.add(cb.equal(root.get("severity"), severity));
            }
            if (projectId != null) {
                predicates.add(cb.equal(root.get("project").get("id"), projectId));
            }
            if (assignedToId != null) {
                predicates.add(cb.equal(root.get("assignedTo").get("id"), assignedToId));
            }
            if (reportedById != null) {
                predicates.add(cb.equal(root.get("reportedBy").get("id"), reportedById));
            }
            if (teamLeadId != null) {
                predicates.add(cb.equal(root.get("project").get("teamLead").get("id"), teamLeadId));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
