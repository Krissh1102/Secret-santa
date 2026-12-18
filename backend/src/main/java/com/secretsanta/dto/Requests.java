package com.secretsanta.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public final class Requests {
    private Requests() {}
    public record CreateGroup(@NotBlank @Size(max = 80) String name, @Size(max = 500) String description,
                              @Min(1) @Max(1_000_000) long budget, @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency,
                              @NotBlank String exchangeDate, @NotBlank String registrationDeadline, @Size(max = 120) String location,
                              @NotBlank @Size(max = 60) String organizerName, @NotBlank @Size(max = 60) String organizerCity) {}
    public record Join(@NotBlank @Size(max = 100) String code, @NotBlank @Size(max = 60) String name, @NotBlank @Size(max = 60) String city) {}
    public record Profile(@NotBlank @Size(max = 60) String name, @NotBlank @Size(max = 60) String city, @Size(max = 300) String imageUrl,
                          @Size(max = 20) List<@Size(max = 300) String> interests, @Size(max = 20) List<@Size(max = 300) String> hobbies) {}
    public record Wishlist(@Size(max = 20) List<@Size(max = 300) String> giftIdeas, @Size(max = 20) List<@Size(max = 300) String> categories,
                           @Size(max = 20) List<@Size(max = 300) String> colors, @Size(max = 20) List<@Size(max = 300) String> hobbies,
                           @Size(max = 20) List<@Size(max = 300) String> brands, @Size(max = 20) List<@Size(max = 300) String> avoid,
                           @Size(max = 20) List<@Size(max = 300) String> urls, @Size(max = 1000) String notes) {}
    public record Exclusion(@NotBlank @Size(max = 100) String giverId, @NotBlank @Size(max = 100) String recipientId) {}
    public record Lock(boolean locked) {}
    public record Dropout(long expectedVersion) {}
}
