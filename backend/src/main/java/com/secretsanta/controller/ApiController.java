package com.secretsanta.controller;

import com.secretsanta.dto.Requests;
import com.secretsanta.service.SecretSantaService;
import com.secretsanta.service.Views;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;


@RestController
public class ApiController {
    private final SecretSantaService service;

    public ApiController(SecretSantaService service) { this.service = service; }

    @GetMapping("/health") Map<String, String> health() { return Map.of("status", "ok"); }

    @PostMapping("/api/groups") ResponseEntity<Views.NewGroup> create(@AuthenticationPrincipal Jwt me, @Valid @RequestBody Requests.CreateGroup b) {
        return ResponseEntity.status(201).body(service.createGroup(me.getSubject(), new SecretSantaService.CreateGroup(
                b.name(), b.description(), b.budget(), b.currency(), b.exchangeDate(), b.registrationDeadline(),
                b.location(), b.organizerName(), b.organizerCity())));
    }
    @GetMapping("/api/groups") Views.Page<Views.GroupSummary> list(@AuthenticationPrincipal Jwt me,
            @RequestParam(defaultValue = "20") int limit, @RequestParam(required = false) String cursor) {
        return service.listGroups(me.getSubject(), limit, cursor);
    }
    @GetMapping("/api/groups/{groupId}") Views.Group get(@AuthenticationPrincipal Jwt me, @PathVariable String groupId) {
        return service.getGroup(me.getSubject(), groupId);
    }
    @PostMapping("/api/groups/{groupId}/join") ResponseEntity<Void> join(@AuthenticationPrincipal Jwt me, @PathVariable String groupId, @Valid @RequestBody Requests.Join b) {
        service.join(me.getSubject(), groupId, b.code(), b.name(), b.city());
        return ResponseEntity.noContent().build();
    }
    @PostMapping("/api/groups/{groupId}/invite") Views.NewGroup invite(@AuthenticationPrincipal Jwt me, @PathVariable String groupId) {
        return service.regenerateInvite(me.getSubject(), groupId);
    }
    @PostMapping("/api/groups/{groupId}/lock") ResponseEntity<Void> lock(@AuthenticationPrincipal Jwt me, @PathVariable String groupId, @RequestBody Requests.Lock b) {
        service.setLocked(me.getSubject(), groupId, b.locked());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/groups/{groupId}/participants") Views.Page<Views.Participant> participants(@AuthenticationPrincipal Jwt me,
            @PathVariable String groupId, @RequestParam(defaultValue = "20") int limit, @RequestParam(required = false) String cursor) {
        return service.participants(me.getSubject(), groupId, limit, cursor);
    }
    @DeleteMapping("/api/groups/{groupId}/participants/{userId}") ResponseEntity<Void> remove(@AuthenticationPrincipal Jwt me,
            @PathVariable String groupId, @PathVariable String userId) {
        service.removeParticipant(me.getSubject(), groupId, userId);
        return ResponseEntity.noContent().build();
    }
    @PutMapping("/api/groups/{groupId}/profile") ResponseEntity<Void> profile(@AuthenticationPrincipal Jwt me, @PathVariable String groupId, @Valid @RequestBody Requests.Profile b) {
        service.updateProfile(me.getSubject(), groupId, new Views.Profile(b.name(), b.city(), b.imageUrl(), b.interests(), b.hobbies()));
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/api/groups/{groupId}/wishlist") ResponseEntity<Void> putWishlist(@AuthenticationPrincipal Jwt me, @PathVariable String groupId, @Valid @RequestBody Requests.Wishlist b) {
        service.putWishlist(me.getSubject(), groupId, new Views.Wishlist(b.giftIdeas(), b.categories(), b.colors(), b.hobbies(), b.brands(), b.avoid(), b.urls(), b.notes()));
        return ResponseEntity.noContent().build();
    }
    @GetMapping("/api/groups/{groupId}/wishlist/me") Views.Wishlist myWishlist(@AuthenticationPrincipal Jwt me, @PathVariable String groupId) {
        return service.myWishlist(me.getSubject(), groupId);
    }

    @GetMapping("/api/groups/{groupId}/exclusions") List<Views.ExclusionRule> exclusions(@AuthenticationPrincipal Jwt me, @PathVariable String groupId) {
        return service.exclusions(me.getSubject(), groupId);
    }
    @PostMapping("/api/groups/{groupId}/exclusions") ResponseEntity<Views.ExclusionRule> addExclusion(@AuthenticationPrincipal Jwt me,
            @PathVariable String groupId, @Valid @RequestBody Requests.Exclusion b) {
        return ResponseEntity.status(201).body(service.addExclusion(me.getSubject(), groupId, b.giverId(), b.recipientId()));
    }
    @DeleteMapping("/api/groups/{groupId}/exclusions/{ruleId}") ResponseEntity<Void> removeExclusion(@AuthenticationPrincipal Jwt me,
            @PathVariable String groupId, @PathVariable String ruleId) {
        service.removeExclusion(me.getSubject(), groupId, ruleId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/groups/{groupId}/draw") ResponseEntity<Void> draw(@AuthenticationPrincipal Jwt me, @PathVariable String groupId) {
        service.draw(me.getSubject(), groupId);
        return ResponseEntity.accepted().build();
    }
    @GetMapping("/api/groups/{groupId}/my-assignment") Views.Assignment mine(@AuthenticationPrincipal Jwt me, @PathVariable String groupId) {
        return service.myAssignment(me.getSubject(), groupId);
    }
    @PostMapping("/api/groups/{groupId}/participants/{userId}/dropout") Map<String, Long> dropout(@AuthenticationPrincipal Jwt me,
            @PathVariable String groupId, @PathVariable String userId, @RequestBody Requests.Dropout b) {
        return Map.of("version", service.dropout(me.getSubject(), groupId, userId, b.expectedVersion()));
    }

    @GetMapping("/api/notifications") Views.Page<Views.Notification> notifications(@AuthenticationPrincipal Jwt me,
            @RequestParam(defaultValue = "20") int limit, @RequestParam(required = false) String cursor) {
        return service.notifications(me.getSubject(), limit, cursor);
    }
    @PatchMapping("/api/notifications/{notificationId}/read") ResponseEntity<Void> read(@AuthenticationPrincipal Jwt me, @PathVariable String notificationId) {
        service.markRead(me.getSubject(), notificationId);
        return ResponseEntity.noContent().build();
    }
}
