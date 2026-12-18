package com.secretsanta.matching;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

class MatcherTest {
    final Matcher matcher = new Matcher(new Random(42));

    static List<String> people(int n) {
        return java.util.stream.IntStream.range(0, n).mapToObj(i -> "p" + i).toList();
    }
    static Exclusion no(String g, String r) { return new Exclusion(g, r); }

    @Test void validUniqueAndNeverSelf() {
        for (int n = 3; n <= 45; n++) {
            Map<String, String> result = matcher.draw(people(n), Set.of());
            assertEquals(n, new HashSet<>(result.values()).size());
            result.forEach((g, r) -> assertNotEquals(g, r));
        }
    }
    @Test void exclusionsAreDirected() {
        // Only one derangement of three survives, and it still uses p1 -> p0.
        var result = matcher.draw(people(3), Set.of(no("p0", "p1")));
        assertEquals(Map.of("p0", "p2", "p2", "p1", "p1", "p0"), result);
    }
    @Test void detectsImpossibleAndExplains() {
        var error = assertThrows(ImpossibleMatchException.class, () -> matcher.draw(people(4),
                Set.of(no("p0", "p2"), no("p0", "p3"), no("p1", "p2"), no("p1", "p3"), no("p0", "p1"))));
        assertTrue(error.recipients().size() < error.givers().size(), "Hall violator");
    }
    @Test void tightConstraintsStillSolved() {
        List<String> ids = people(30);
        Set<Exclusion> only = new HashSet<>();   // each person may only draw the next one
        for (int i = 0; i < 30; i++)
            for (int j = 0; j < 30; j++)
                if (j != (i + 1) % 30 && i != j) only.add(no("p" + i, "p" + j));
        var result = matcher.draw(ids, only);
        for (int i = 0; i < 30; i++) assertEquals("p" + (i + 1) % 30, result.get("p" + i));
    }
    @Test void smallGroups() {
        assertThrows(ImpossibleMatchException.class, () -> matcher.draw(people(1), Set.of()));
        assertEquals(Map.of("p0", "p1", "p1", "p0"), matcher.draw(people(2), Set.of()));
    }
    @Test void drawsAreRandomAndRoughlyUniform() {
        Map<Map<String, String>, Integer> seen = new HashMap<>();
        for (int i = 0; i < 9000; i++) seen.merge(matcher.draw(people(4), Set.of()), 1, Integer::sum);
        assertEquals(9, seen.size(), "4 people have 9 derangements");
        seen.values().forEach(count -> assertTrue(count > 850 && count < 1150, () -> "count " + count));
    }
    @Test void repairUsesOneChangeWhenPossible() {
        Map<String, String> before = Map.of("p0", "p1", "p1", "p2", "p2", "p3", "p3", "p4", "p4", "p0");
        var after = matcher.minimumChange(List.of("p0", "p1", "p3", "p4"), Set.of(), before);
        assertEquals(1, changes(before, after));
        assertEquals("p3", after.get("p1"));
    }
    @Test void widensRepairWhenLocalFixIsForbidden() {
        Map<String, String> before = Map.of("p0", "p1", "p1", "p2", "p2", "p3", "p3", "p4", "p4", "p0");
        var after = matcher.minimumChange(List.of("p0", "p1", "p3", "p4"), Set.of(no("p1", "p3")), before);
        assertTrue(changes(before, after) > 1);
        assertTrue(Matcher.isValid(List.of("p0", "p1", "p3", "p4"), Set.of(no("p1", "p3")), after));
    }
    /** Optimality proof by brute force on thousands of random instances. */
    @Test void minimumChangeAgreesWithExhaustiveSearch() {
        Random random = new Random(7);
        for (int trial = 0; trial < 3000; trial++) {
            List<String> ids = people(3 + random.nextInt(4));
            Set<Exclusion> rules = new HashSet<>();
            for (String g : ids) for (String r : ids) if (!g.equals(r) && random.nextDouble() < 0.3) rules.add(no(g, r));
            Map<String, String> before = new HashMap<>();
            for (String g : ids) before.put(g, ids.get(random.nextInt(ids.size())));
            int best = bruteForce(ids, rules, before, new HashMap<>(), 0);
            if (best == Integer.MAX_VALUE) {
                assertThrows(ImpossibleMatchException.class, () -> matcher.minimumChange(ids, rules, before));
            } else {
                var after = matcher.minimumChange(ids, rules, before);
                assertTrue(Matcher.isValid(ids, rules, after));
                assertEquals(best, changes(before, after));
            }
        }
    }

    static long changes(Map<String, String> before, Map<String, String> after) {
        return after.entrySet().stream().filter(e -> !e.getValue().equals(before.get(e.getKey()))).count();
    }
    static int bruteForce(List<String> ids, Set<Exclusion> rules, Map<String, String> before,
                          Map<String, String> partial, int index) {
        if (index == ids.size())
            return Matcher.isValid(ids, rules, partial) ? (int) changes(before, partial) : Integer.MAX_VALUE;
        int best = Integer.MAX_VALUE;
        for (String r : ids) {
            if (partial.containsValue(r)) continue;
            partial.put(ids.get(index), r);
            best = Math.min(best, bruteForce(ids, rules, before, partial, index + 1));
            partial.remove(ids.get(index));
        }
        return best;
    }
}
