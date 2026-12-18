package com.secretsanta.service;

import static org.junit.jupiter.api.Assertions.*;

import com.secretsanta.exception.ApiException;
import com.secretsanta.matching.Matcher;
import com.secretsanta.support.InMemoryStore;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.function.Executable;

class ServiceTest {
    InMemoryStore store = new InMemoryStore();
    SecretSantaService service = new SecretSantaService(store, new Matcher(),
            Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneOffset.UTC));
    String group;
    List<String> users = List.of("org", "ana", "bo", "cy", "di", "ed");

    @BeforeEach void setUp() {
        var created = service.createGroup("org", new SecretSantaService.CreateGroup(
                "Friends", "", 1500, "INR", "2026-12-24", "2026-12-10", "", "Org", "Pune"));
        group = created.groupId();
        users.stream().skip(1).forEach(u -> service.join(u, group, created.inviteCode(), u, "City"));
        for (String u : users) service.putWishlist(u, group, wishlist("secret-of-" + u));
    }
    static Views.Wishlist wishlist(String idea) {
        return new Views.Wishlist(List.of(idea), null, null, null, null, null, null, "");
    }
    void drawNow() { service.setLocked("org", group, true); service.draw("org", group); }
    Map<String, String> mapping(Collection<String> who) {   // test-only: asks as each giver in turn
        Map<String, String> m = new HashMap<>();
        who.forEach(u -> m.put(u, service.myAssignment(u, group).recipient().userId()));
        return m;
    }
    static void assertStatus(int status, Executable call) {
        assertEquals(status, assertThrows(ApiException.class, call).status());
    }

    @Test void drawIsCompleteAndEachGiverSeesOnlyTheirRecipient() {
        drawNow();
        var m = mapping(users);
        assertEquals(new HashSet<>(users), new HashSet<>(m.values()));
        for (String u : users) {
            var a = service.myAssignment(u, group);
            assertNotEquals(u, a.recipient().userId());
            assertEquals(List.of("secret-of-" + a.recipient().userId()), a.wishlist().giftIdeas());
            assertEquals(List.of("secret-of-" + u), service.myWishlist(u, group).giftIdeas());
        }
    }
    @Test void organizerViewsCarryNoMappingOrWishlists() {
        drawNow();
        String everything = service.getGroup("org", group).toString() + service.exclusions("org", group)
                + service.notifications("org", 50, null);
        assertFalse(everything.contains("secret-of-"));
        assertFalse(everything.contains("recipient"));
    }
    @Test void outsidersGetNotFound() {
        drawNow();
        assertStatus(404, () -> service.getGroup("eve", group));
        assertStatus(404, () -> service.myAssignment("eve", group));
        assertStatus(404, () -> service.myWishlist("eve", group));
        assertStatus(404, () -> service.draw("eve", group));
        assertStatus(404, () -> service.dropout("eve", group, "ana", 1));
        assertStatus(404, () -> service.join("eve", group, group + ".wrong", "Eve", "X"));
    }
    @Test void onlyOrganizerDrawsAndDropsOut() {
        service.setLocked("org", group, true);
        assertStatus(403, () -> service.draw("ana", group));
        service.draw("org", group);
        assertStatus(403, () -> service.dropout("ana", group, "bo", 1));
        assertStatus(409, () -> service.draw("org", group));
    }
    @Test void exclusionsHoldAndImpossibleDrawCommitsNothing() {
        for (String r : users) if (!r.equals("ana")) service.addExclusion("org", group, "ana", r);
        service.setLocked("org", group, true);
        var error = assertThrows(ApiException.class, () -> service.draw("org", group));
        assertEquals(422, error.status());
        assertTrue(error.getMessage().contains("ana can only draw nobody"));
        assertEquals("LOCKED", service.getGroup("org", group).status());
        assertTrue(store.query("GROUP#" + group, "ASSIGN#").isEmpty());
    }
    @Test void dropoutRevokesAccessPreservesOthersAndNotifiesOnlyChanged() {
        drawNow();
        var before = mapping(users);
        assertEquals(2, service.dropout("org", group, "bo", 1));
        var left = users.stream().filter(u -> !u.equals("bo")).toList();
        var after = mapping(left);
        assertEquals(new HashSet<>(left), new HashSet<>(after.values()));
        var changed = left.stream().filter(u -> !after.get(u).equals(before.get(u))).toList();
        // One change closes the gap; two are unavoidable if bo's giver was also bo's recipient.
        String giverOfBo = left.stream().filter(u -> before.get(u).equals("bo")).findFirst().orElseThrow();
        assertEquals(giverOfBo.equals(before.get("bo")) ? 2 : 1, changed.size());
        for (String u : left)
            assertEquals(changed.contains(u), service.notifications(u, 50, null).items().stream()
                    .anyMatch(n -> n.type().equals("REASSIGNED")), u);
        assertStatus(404, () -> service.myAssignment("bo", group));
        assertStatus(404, () -> service.getGroup("bo", group));
        assertStatus(404, () -> service.join("bo", group, "x", "bo", "c"));
    }
    @Test void multipleDropoutsThenRefuseBelowThree() {
        drawNow();
        service.dropout("org", group, "ana", 1);
        service.dropout("org", group, "bo", 2);
        service.dropout("org", group, "cy", 3);
        var left = List.of("org", "di", "ed");
        assertEquals(new HashSet<>(left), new HashSet<>(mapping(left).values()));
        assertStatus(422, () -> service.dropout("org", group, "di", 4));
    }
    @Test void impossibleRepairKeepsPreviousState() {
        for (String r : List.of("org", "bo", "cy", "di")) service.addExclusion("org", group, "ana", r);
        drawNow();                                   // ana must draw ed
        var before = mapping(users);
        assertStatus(422, () -> service.dropout("org", group, "ed", 1));
        assertEquals(before, mapping(users));
        assertEquals(1, service.getGroup("org", group).assignmentVersion());
    }
    @Test void staleVersionIsRejected() {
        drawNow();
        service.dropout("org", group, "ana", 1);
        assertStatus(409, () -> service.dropout("org", group, "bo", 1));
    }
    @Test void simultaneousDropoutsCommitExactlyOnce() throws Exception {
        drawNow();
        var barrier = new CyclicBarrier(2);
        store.beforeTransact = () -> {
            try { barrier.await(5, TimeUnit.SECONDS); } catch (Exception e) { throw new RuntimeException(e); }
        };
        try (var pool = Executors.newFixedThreadPool(2)) {
            var results = pool.invokeAll(List.<Callable<Long>>of(
                    () -> service.dropout("org", group, "ana", 1), () -> service.dropout("org", group, "bo", 1)));
            int ok = 0, conflicts = 0;
            for (var f : results) {
                try { f.get(); ok++; }
                catch (ExecutionException e) { assertEquals(409, ((ApiException) e.getCause()).status()); conflicts++; }
            }
            assertEquals(1, ok);
            assertEquals(1, conflicts);
        }
        store.beforeTransact = () -> {};
        var left = service.getGroup("org", group).participants().stream().map(Views.Participant::userId).toList();
        assertEquals(5, left.size());
        assertEquals(new HashSet<>(left), new HashSet<>(mapping(left).values()));
    }
    @Test void fullSizeGroupFitsOneTransaction() {
        var c = service.createGroup("boss", new SecretSantaService.CreateGroup(
                "Big", "", 10, "USD", "2026-12-24", "2026-12-10", "", "Boss", "Pune"));
        for (int i = 1; i < 45; i++) service.join("u" + i, c.groupId(), c.inviteCode(), "u" + i, "C");
        assertStatus(409, () -> service.join("late", c.groupId(), c.inviteCode(), "late", "C"));
        service.setLocked("boss", c.groupId(), true);
        service.draw("boss", c.groupId());
        service.dropout("boss", c.groupId(), "u1", 1);
    }
    @Test void paginationAndValidation() {
        var first = service.participants("ana", group, 4, null);
        assertEquals(4, first.items().size());
        assertEquals(2, service.participants("ana", group, 4, first.nextCursor()).items().size());
        assertStatus(400, () -> service.putWishlist("ana", group,
                new Views.Wishlist(null, null, null, null, null, null, List.of("javascript:alert(1)"), "")));
    }
}
