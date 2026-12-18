package com.secretsanta.service;

import com.secretsanta.exception.ApiException;
import com.secretsanta.matching.*;
import com.secretsanta.repository.Store;
import com.secretsanta.repository.Store.Write;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;


public class SecretSantaService {
    public static final int MAX_PARTICIPANTS = 45;
    public static final int MIN_PARTICIPANTS = 3;
    private static final String META = "META";

    private final Store store;
    private final Matcher matcher;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public SecretSantaService(Store store, Matcher matcher, Clock clock) {
        this.store = store;
        this.matcher = matcher;
        this.clock = clock;
    }

    // ---------------------------------------------------------------- groups

    public record CreateGroup(String name, String description, long budget, String currency,
                              String exchangeDate, String registrationDeadline, String location,
                              String organizerName, String organizerCity) {}

    public Views.NewGroup createGroup(String userId, CreateGroup in) {
        String name = text(in.name(), "Group name", 80, true);
        if (in.budget() <= 0 || in.budget() > 1_000_000) throw ApiException.bad("Budget must be between 1 and 1000000");
        if (in.currency() == null || !in.currency().matches("[A-Z]{3}")) throw ApiException.bad("Currency must be a 3-letter code");
        LocalDate exchange = date(in.exchangeDate(), "Exchange date");
        LocalDate deadline = date(in.registrationDeadline(), "Registration deadline");
        if (deadline.isBefore(today()) || exchange.isBefore(deadline))
            throw ApiException.bad("Dates must run: today, then registration deadline, then exchange date");

        String groupId = id();
        String secret = id();
        Map<String, Object> meta = item(gpk(groupId), META,
                "groupId", groupId, "ownerId", userId, "name", name,
                "description", text(in.description(), "Description", 500, false),
                "budget", in.budget(), "currency", in.currency(),
                "exchangeDate", exchange.toString(), "registrationDeadline", deadline.toString(),
                "location", text(in.location(), "Location", 120, false),
                "status", "OPEN", "assignmentVersion", 0L, "rev", 1L, "inviteHash", hash(secret));
        store.transact(List.of(Write.create(meta),
                Write.create(member(groupId, userId, in.organizerName(), in.organizerCity())),
                audit(groupId, userId, "GROUP_CREATED")));
        return new Views.NewGroup(groupId, groupId + "." + secret);
    }

    public Views.Page<Views.GroupSummary> listGroups(String userId, int limit, String cursor) {
        Views.Page<Map<String, Object>> page = page(store.queryIndex("USER#" + userId).stream()
                .filter(m -> "ACTIVE".equals(m.get("state")) || isOwner(m, userId))
                .toList(), m -> str(m, "gsi1sk"), limit, cursor);
        List<Views.GroupSummary> items = page.items().stream().map(m -> {
            String groupId = str(m, "groupId");
            Map<String, Object> meta = meta(groupId);
            List<Map<String, Object>> active = activeMembers(groupId);
            return new Views.GroupSummary(groupId, str(meta, "name"), num(meta, "budget"), str(meta, "currency"),
                    str(meta, "exchangeDate"), str(meta, "status"), userId.equals(meta.get("ownerId")),
                    active.size(), (int) active.stream().filter(a -> bool(a, "wishlistComplete")).count(),
                    bool(m, "wishlistComplete"));
        }).toList();
        return new Views.Page<>(items, page.nextCursor());
    }

    public Views.Group getGroup(String userId, String groupId) {
        Map<String, Object> meta = requireAccess(userId, groupId);
        Optional<Map<String, Object>> mine = store.get(gpk(groupId), "MEMBER#" + userId).filter(this::isActive);
        String owner = str(meta, "ownerId");
        return new Views.Group(groupId, str(meta, "name"), str(meta, "description"), num(meta, "budget"),
                str(meta, "currency"), str(meta, "exchangeDate"), str(meta, "registrationDeadline"),
                str(meta, "location"), str(meta, "status"), num(meta, "assignmentVersion"), userId.equals(owner),
                mine.isPresent(),
                activeMembers(groupId).stream().map(m -> participant(m, owner)).toList(),
                mine.map(this::profile).orElse(null));
    }

    /** Issues a new code; any earlier code stops working. Only the hash is stored. */
    public Views.NewGroup regenerateInvite(String userId, String groupId) {
        Map<String, Object> meta = requireOwner(userId, groupId);
        requireStatus(meta, "OPEN");
        String secret = id();
        commit(meta, Map.of("inviteHash", hash(secret)), audit(groupId, userId, "INVITE_ROTATED"));
        return new Views.NewGroup(groupId, groupId + "." + secret);
    }

    public void join(String userId, String groupId, String code, String name, String city) {
        Map<String, Object> meta = meta(groupId);
        String secret = code == null ? "" : code.substring(code.indexOf('.') + 1);
        if (!MessageDigest.isEqual(hash(secret).getBytes(StandardCharsets.UTF_8),
                str(meta, "inviteHash").getBytes(StandardCharsets.UTF_8))) throw ApiException.notFound();
        if (store.get(gpk(groupId), "MEMBER#" + userId).filter(this::isActive).isPresent()) return;
        requireStatus(meta, "OPEN");
        if (today().isAfter(LocalDate.parse(str(meta, "registrationDeadline"))))
            throw ApiException.conflict("Registration has closed");
        if (activeMembers(groupId).size() >= MAX_PARTICIPANTS) throw ApiException.conflict("This group is full");
        commit(meta, Map.of(), Write.put(member(groupId, userId, name, city)), audit(groupId, userId, "JOINED"));
    }

    // ---------------------------------------------------------------- participants

    public Views.Page<Views.Participant> participants(String userId, String groupId, int limit, String cursor) {
        String owner = str(requireAccess(userId, groupId), "ownerId");
        var page = page(activeMembers(groupId), m -> str(m, "userId"), limit, cursor);
        return new Views.Page<>(page.items().stream().map(m -> participant(m, owner)).toList(), page.nextCursor());
    }

    public void updateProfile(String userId, String groupId, Views.Profile in) {
        Map<String, Object> meta = meta(groupId);
        Map<String, Object> member = new HashMap<>(requireMember(userId, groupId));
        member.put("name", text(in.name(), "Name", 60, true));
        member.put("city", text(in.city(), "City", 60, true));
        member.put("imageUrl", url(in.imageUrl()));
        member.put("interests", list(in.interests(), "Interests"));
        member.put("hobbies", list(in.hobbies(), "Hobbies"));
        guarded(meta, Write.put(member));
    }

    /** Removal or voluntary exit before the draw. After the draw, use dropout. */
    public void removeParticipant(String userId, String groupId, String targetId) {
        Map<String, Object> meta = requireAccess(userId, groupId);
        if (!userId.equals(targetId) && !userId.equals(meta.get("ownerId")))
            throw ApiException.forbidden("Only the organizer can remove other people");
        if ("DRAWN".equals(meta.get("status"))) throw ApiException.conflict("The draw is done. Use dropout instead");
        requireMember(targetId, groupId);
        commit(meta, Map.of(), Write.delete(gpk(groupId), "MEMBER#" + targetId),
                Write.delete(gpk(groupId), "WISHLIST#" + targetId), audit(groupId, userId, "REMOVED"));
    }

    // ---------------------------------------------------------------- wishlists

    public void putWishlist(String userId, String groupId, Views.Wishlist in) {
        Map<String, Object> meta = meta(groupId);
        Map<String, Object> member = new HashMap<>(requireMember(userId, groupId));
        List<String> urls = list(in.urls(), "Links").stream().map(this::url).toList();
        Map<String, Object> wishlist = item(gpk(groupId), "WISHLIST#" + userId,
                "giftIdeas", list(in.giftIdeas(), "Gift ideas"), "categories", list(in.categories(), "Categories"),
                "colors", list(in.colors(), "Colors"), "hobbies", list(in.hobbies(), "Hobbies"),
                "brands", list(in.brands(), "Brands"), "avoid", list(in.avoid(), "Things to avoid"),
                "urls", urls, "notes", text(in.notes(), "Notes", 1000, false));
        member.put("wishlistComplete", !((List<?>) wishlist.get("giftIdeas")).isEmpty());
        guarded(meta, Write.put(wishlist), Write.put(member));
    }

    public Views.Wishlist myWishlist(String userId, String groupId) {
        requireMember(userId, groupId);
        return wishlist(groupId, userId);
    }

    // ---------------------------------------------------------------- exclusions

    public List<Views.ExclusionRule> exclusions(String userId, String groupId) {
        requireOwner(userId, groupId);
        return store.query(gpk(groupId), "EXCL#").stream()
                .map(e -> new Views.ExclusionRule(str(e, "ruleId"), str(e, "giverId"), str(e, "recipientId")))
                .toList();
    }

    public Views.ExclusionRule addExclusion(String userId, String groupId, String giverId, String recipientId) {
        Map<String, Object> meta = requireOwner(userId, groupId);
        // Rejecting a rule that clashes with a live draw would reveal that pair, so no additions after it.
        if ("DRAWN".equals(meta.get("status"))) throw ApiException.conflict("Rules cannot be added after the draw");
        if (Objects.equals(giverId, recipientId)) throw ApiException.bad("Choose two different people");
        requireMember(giverId, groupId);
        requireMember(recipientId, groupId);
        String ruleId = giverId + "~" + recipientId;
        commit(meta, Map.of(), Write.put(item(gpk(groupId), "EXCL#" + ruleId,
                "ruleId", ruleId, "giverId", giverId, "recipientId", recipientId)));
        return new Views.ExclusionRule(ruleId, giverId, recipientId);
    }

    public void removeExclusion(String userId, String groupId, String ruleId) {
        Map<String, Object> meta = requireOwner(userId, groupId);
        commit(meta, Map.of(), Write.delete(gpk(groupId), "EXCL#" + ruleId));
    }

    // ---------------------------------------------------------------- draw

    public void setLocked(String userId, String groupId, boolean locked) {
        Map<String, Object> meta = requireOwner(userId, groupId);
        requireStatus(meta, locked ? "OPEN" : "LOCKED");
        commit(meta, Map.of("status", locked ? "LOCKED" : "OPEN"), audit(groupId, userId, locked ? "LOCKED" : "UNLOCKED"));
    }

    public void draw(String userId, String groupId) {
        Map<String, Object> meta = requireOwner(userId, groupId);
        requireStatus(meta, "LOCKED");
        List<Map<String, Object>> members = activeMembers(groupId);
        if (members.size() < MIN_PARTICIPANTS) throw ApiException.unprocessable("A draw needs at least 3 people");
        List<String> ids = members.stream().map(m -> str(m, "userId")).toList();
        Map<String, String> result = solve(members, () -> matcher.draw(ids, exclusionSet(groupId)));

        List<Write> writes = new ArrayList<>();
        result.forEach((giver, recipient) -> {
            writes.add(Write.create(assignment(groupId, giver, recipient, 1)));
            writes.add(notification(giver, groupId, "DRAWN", "The draw for " + meta.get("name") + " is ready. Open your gift."));
        });
        writes.add(audit(groupId, userId, "DRAW_COMPLETED"));
        commit(meta, Map.of("status", "DRAWN", "assignmentVersion", 1L), writes.toArray(Write[]::new));
    }

    /** The only read of an assignment, and it is keyed by the caller's own id. */
    public Views.Assignment myAssignment(String userId, String groupId) {
        // Reading rev before and after guarantees we never mix data from two versions.
        requireMember(userId, groupId);
        Map<String, Object> meta = meta(groupId);
        if (!"DRAWN".equals(meta.get("status"))) throw ApiException.conflict("The draw has not happened yet");
        Map<String, Object> row = store.get(gpk(groupId), "ASSIGN#" + userId).orElseThrow(ApiException::notFound);
        String recipientId = str(row, "recipientId");
        Map<String, Object> recipient = store.get(gpk(groupId), "MEMBER#" + recipientId).orElseThrow(ApiException::notFound);
        return new Views.Assignment(num(meta, "assignmentVersion"), participant(recipient, str(meta, "ownerId")),
                profile(recipient), wishlist(groupId, recipientId), num(meta, "budget"), str(meta, "currency"),
                str(meta, "exchangeDate"));
    }

    // ---------------------------------------------------------------- dropout

    /**
     * Repairs the matching with the fewest possible changes and commits it atomically.
     * Returns only the new version: a change count would tell the organizer something about the mapping.
     */
    public long dropout(String userId, String groupId, String targetId, long expectedVersion) {
        Map<String, Object> meta = requireOwner(userId, groupId);
        requireStatus(meta, "DRAWN");
        long version = num(meta, "assignmentVersion");
        if (version != expectedVersion) throw ApiException.conflict("The draw changed. Refresh and try again");
        Map<String, Object> target = new HashMap<>(requireMember(targetId, groupId));

        List<Map<String, Object>> remaining = activeMembers(groupId).stream()
                .filter(m -> !targetId.equals(m.get("userId"))).toList();
        if (remaining.size() < MIN_PARTICIPANTS)
            throw ApiException.unprocessable("Fewer than 3 people would remain, so nothing was changed");
        List<String> ids = remaining.stream().map(m -> str(m, "userId")).toList();
        Map<String, String> before = store.query(gpk(groupId), "ASSIGN#").stream()
                .collect(Collectors.toMap(a -> str(a, "giverId"), a -> str(a, "recipientId")));
        Map<String, String> after = solve(remaining,
                () -> matcher.minimumChange(ids, exclusionSet(groupId), before));

        long next = version + 1;
        target.put("state", "DROPPED");
        List<Write> writes = new ArrayList<>(List.of(Write.put(target),
                Write.delete(gpk(groupId), "ASSIGN#" + targetId),
                Write.delete(gpk(groupId), "WISHLIST#" + targetId),
                audit(groupId, userId, "DROPOUT")));
        after.forEach((giver, recipient) -> {
            if (recipient.equals(before.get(giver))) return;
            writes.add(Write.put(assignment(groupId, giver, recipient, next)));
            writes.add(notification(giver, groupId, "REASSIGNED",
                    "Your recipient in " + meta.get("name") + " has changed. Open your gift to see who."));
        });
        commit(meta, Map.of("assignmentVersion", next), writes.toArray(Write[]::new));
        return next;
    }

    // ---------------------------------------------------------------- notifications

    public Views.Page<Views.Notification> notifications(String userId, int limit, String cursor) {
        List<Map<String, Object>> all = new ArrayList<>(store.query("USER#" + userId, "NOTIF#"));
        Collections.reverse(all);
        var page = page(all, n -> str(n, "sk"), limit, cursor, Comparator.reverseOrder());
        return new Views.Page<>(page.items().stream().map(n -> new Views.Notification(str(n, "id"),
                str(n, "groupId"), str(n, "type"), str(n, "message"), str(n, "createdAt"), bool(n, "read"))).toList(),
                page.nextCursor());
    }

    public void markRead(String userId, String notificationId) {
        Map<String, Object> found = new HashMap<>(store.get("USER#" + userId, "NOTIF#" + notificationId)
                .orElseThrow(ApiException::notFound));
        found.put("read", true);
        store.transact(List.of(Write.put(found)));
    }

    // ---------------------------------------------------------------- helpers

    private Map<String, String> solve(List<Map<String, Object>> members,
                                      java.util.function.Supplier<Map<String, String>> solver) {
        try {
            return solver.get();
        } catch (ImpossibleMatchException e) {
            // Derived only from exclusion rules (which the organizer wrote), never from assignments.
            Function<Set<String>, String> names = set -> members.stream()
                    .filter(m -> set.contains(str(m, "userId"))).map(m -> str(m, "name"))
                    .sorted().collect(Collectors.joining(", "));
            throw ApiException.unprocessable("No valid draw exists. " + names.apply(e.givers()) + " can only draw "
                    + (e.recipients().isEmpty() ? "nobody" : names.apply(e.recipients()))
                    + ". Remove an exclusion rule and try again. Nothing was changed.");
        }
    }

    private Set<Exclusion> exclusionSet(String groupId) {
        return store.query(gpk(groupId), "EXCL#").stream()
                .map(e -> new Exclusion(str(e, "giverId"), str(e, "recipientId"))).collect(Collectors.toSet());
    }

    /** Applies changes to META and bumps rev, conditional on the rev we read. */
    private void commit(Map<String, Object> meta, Map<String, Object> changes, Write... others) {
        Map<String, Object> next = new HashMap<>(meta);
        next.putAll(changes);
        next.put("rev", num(meta, "rev") + 1);
        List<Write> writes = new ArrayList<>(List.of(others));
        writes.add(Write.replace(next, "rev", num(meta, "rev")));
        transact(writes);
    }

    /** Writes that must not race a group change, without bumping rev themselves. */
    private void guarded(Map<String, Object> meta, Write... others) {
        List<Write> writes = new ArrayList<>(List.of(others));
        writes.add(Write.check(str(meta, "pk"), META, "rev", num(meta, "rev")));
        transact(writes);
    }

    private void transact(List<Write> writes) {
        try {
            store.transact(writes);
        } catch (Store.ConflictException e) {
            throw ApiException.conflict("Someone else changed this group. Refresh and try again");
        }
    }

    private Map<String, Object> meta(String groupId) {
        return store.get(gpk(groupId), META).orElseThrow(ApiException::notFound);
    }
    private Map<String, Object> requireMember(String userId, String groupId) {
        return store.get(gpk(groupId), "MEMBER#" + userId).filter(this::isActive).orElseThrow(ApiException::notFound);
    }
    /** Active members and the organizer. */
    private Map<String, Object> requireAccess(String userId, String groupId) {
        Map<String, Object> meta = meta(groupId);
        if (!userId.equals(meta.get("ownerId"))) requireMember(userId, groupId);
        return meta;
    }
    private Map<String, Object> requireOwner(String userId, String groupId) {
        Map<String, Object> meta = requireAccess(userId, groupId);
        if (!userId.equals(meta.get("ownerId"))) throw ApiException.forbidden("Only the organizer can do this");
        return meta;
    }
    private void requireStatus(Map<String, Object> meta, String status) {
        if (!status.equals(meta.get("status")))
            throw ApiException.conflict("Not allowed while the group is " + str(meta, "status"));
    }
    private boolean isActive(Map<String, Object> member) { return "ACTIVE".equals(member.get("state")); }
    private boolean isOwner(Map<String, Object> member, String userId) {
        return userId.equals(meta(str(member, "groupId")).get("ownerId"));
    }
    private List<Map<String, Object>> activeMembers(String groupId) {
        return store.query(gpk(groupId), "MEMBER#").stream().filter(this::isActive).toList();
    }

    private Map<String, Object> member(String groupId, String userId, String name, String city) {
        return item(gpk(groupId), "MEMBER#" + userId, "groupId", groupId, "userId", userId,
                "gsi1pk", "USER#" + userId, "gsi1sk", "GROUP#" + groupId, "state", "ACTIVE",
                "name", text(name, "Name", 60, true), "city", text(city, "City", 60, true),
                "imageUrl", "", "interests", List.of(), "hobbies", List.of(), "wishlistComplete", false);
    }
    private Map<String, Object> assignment(String groupId, String giver, String recipient, long version) {
        return item(gpk(groupId), "ASSIGN#" + giver, "giverId", giver, "recipientId", recipient, "version", version);
    }
    private Write notification(String userId, String groupId, String type, String message) {
        String now = Instant.now(clock).toString();
        String notificationId = now + "_" + id().substring(0, 8);
        return Write.create(item("USER#" + userId, "NOTIF#" + notificationId, "id", notificationId,
                "groupId", groupId, "type", type, "message", message, "createdAt", now, "read", false));
    }
    private Write audit(String groupId, String actor, String action) {
        String now = Instant.now(clock).toString();
        return Write.create(item(gpk(groupId), "AUDIT#" + now + "#" + id().substring(0, 8),
                "actor", actor, "action", action, "at", now));
    }

    private Views.Participant participant(Map<String, Object> m, String ownerId) {
        return new Views.Participant(str(m, "userId"), str(m, "name"), str(m, "city"), str(m, "imageUrl"),
                bool(m, "wishlistComplete"), ownerId.equals(m.get("userId")));
    }
    private Views.Profile profile(Map<String, Object> m) {
        return new Views.Profile(str(m, "name"), str(m, "city"), str(m, "imageUrl"), strings(m, "interests"), strings(m, "hobbies"));
    }
    private Views.Wishlist wishlist(String groupId, String userId) {
        Map<String, Object> w = store.get(gpk(groupId), "WISHLIST#" + userId).orElse(Map.of());
        return new Views.Wishlist(strings(w, "giftIdeas"), strings(w, "categories"), strings(w, "colors"),
                strings(w, "hobbies"), strings(w, "brands"), strings(w, "avoid"), strings(w, "urls"), str(w, "notes"));
    }

    private static <T> Views.Page<T> page(List<T> all, Function<T, String> key, int limit, String cursor) {
        return page(all.stream().sorted(Comparator.comparing(key)).toList(), key, limit, cursor, Comparator.naturalOrder());
    }
    private static <T> Views.Page<T> page(List<T> ordered, Function<T, String> key, int limit, String cursor,
                                          Comparator<String> order) {
        int size = Math.max(1, Math.min(limit, 50));
        List<T> rest = cursor == null || cursor.isEmpty() ? ordered
                : ordered.stream().filter(i -> order.compare(key.apply(i), cursor) > 0).toList();
        if (rest.size() <= size) return new Views.Page<>(rest, null);
        return new Views.Page<>(rest.subList(0, size), key.apply(rest.get(size - 1)));
    }

    private LocalDate today() { return LocalDate.now(clock); }
    private String id() {
        byte[] bytes = new byte[16];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
    private static LocalDate date(String value, String label) {
        try {
            return LocalDate.parse(value);
        } catch (RuntimeException e) {
            throw ApiException.bad(label + " must be a date (YYYY-MM-DD)");
        }
    }
    private static String text(String value, String label, int max, boolean required) {
        String v = value == null ? "" : value.strip();
        if (required && v.isEmpty()) throw ApiException.bad(label + " is required");
        if (v.length() > max) throw ApiException.bad(label + " is too long");
        return v;
    }
    private static List<String> list(List<String> values, String label) {
        if (values == null) return List.of();
        List<String> clean = values.stream().filter(Objects::nonNull).map(String::strip).filter(s -> !s.isEmpty()).toList();
        if (clean.size() > 20 || clean.stream().anyMatch(s -> s.length() > 300))
            throw ApiException.bad(label + ": at most 20 entries of 300 characters");
        return clean;
    }
    /** Only https links, so a wishlist cannot carry javascript: URLs. */
    private String url(String value) {
        String v = text(value, "Link", 300, false);
        if (!v.isEmpty() && !v.startsWith("https://")) throw ApiException.bad("Links must start with https://");
        return v;
    }

    private static String gpk(String groupId) { return "GROUP#" + groupId; }
    private static Map<String, Object> item(String pk, String sk, Object... pairs) {
        Map<String, Object> m = new HashMap<>();
        m.put("pk", pk);
        m.put("sk", sk);
        for (int i = 0; i < pairs.length; i += 2) m.put((String) pairs[i], pairs[i + 1]);
        return m;
    }
    private static String str(Map<String, Object> m, String k) { return (String) m.getOrDefault(k, ""); }
    private static long num(Map<String, Object> m, String k) { return ((Number) m.get(k)).longValue(); }
    private static boolean bool(Map<String, Object> m, String k) { return Boolean.TRUE.equals(m.get(k)); }
    @SuppressWarnings("unchecked")
    private static List<String> strings(Map<String, Object> m, String k) { return (List<String>) m.getOrDefault(k, List.of()); }
}
