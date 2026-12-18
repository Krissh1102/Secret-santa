package com.secretsanta.service;

import java.util.List;


public final class Views {
    private Views() {}

    public record Page<T>(List<T> items, String nextCursor) {}
    public record Participant(String userId, String name, String city, String imageUrl,
                              boolean wishlistComplete, boolean organizer) {}
    public record Profile(String name, String city, String imageUrl, List<String> interests, List<String> hobbies) {}
    public record Wishlist(List<String> giftIdeas, List<String> categories, List<String> colors, List<String> hobbies,
                           List<String> brands, List<String> avoid, List<String> urls, String notes) {}
    public record GroupSummary(String groupId, String name, long budget, String currency, String exchangeDate,
                               String status, boolean organizer, int participantCount, int wishlistsComplete,
                               boolean myWishlistComplete) {}
    public record Group(String groupId, String name, String description, long budget, String currency,
                        String exchangeDate, String registrationDeadline, String location, String status,
                        long assignmentVersion, boolean organizer, boolean participating,
                        List<Participant> participants, Profile myProfile) {}
    public record NewGroup(String groupId, String inviteCode) {}
    public record Assignment(long version, Participant recipient, Profile profile, Wishlist wishlist,
                             long budget, String currency, String exchangeDate) {}
    public record ExclusionRule(String ruleId, String giverId, String recipientId) {}
    public record Notification(String id, String groupId, String type, String message, String createdAt, boolean read) {}
}
