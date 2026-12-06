package BugTrack.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import BugTrack.dto.BugTriageRequest;
import BugTrack.dto.BugTriageResponse;
import BugTrack.service.SmartTriageService;

/**
 * REST endpoint exposing rule-based Smart Bug Triage suggestions.
 */
@RestController
@RequestMapping("/api/bugs")
public class SmartTriageController {

    private final SmartTriageService smartTriageService;

    public SmartTriageController(SmartTriageService smartTriageService) {
        this.smartTriageService = smartTriageService;
    }

    @PostMapping("/triage")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<BugTriageResponse> suggestTriage(@RequestBody BugTriageRequest request) {
        return ResponseEntity.ok(smartTriageService.suggestTriage(request));
    }
}
