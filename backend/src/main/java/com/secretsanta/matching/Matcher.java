package com.secretsanta.matching;

import java.security.SecureRandom;
import java.util.*;


public final class Matcher {
    private static final int SAMPLE_ATTEMPTS = 200;
    private static final long FORBIDDEN = 1_000_000L;
    private final Random random;

    public Matcher() { this(new SecureRandom()); }
    public Matcher(Random random) { this.random = random; }

    /**
     * Fresh draw. Rejection sampling of whole permutations is exactly uniform over the valid
     * draws; when constraints are so tight that sampling misses, the complete solver below decides.
     */
    public Map<String, String> draw(List<String> participants, Set<Exclusion> exclusions) {
        List<String> givers = distinct(participants);
        List<String> recipients = new ArrayList<>(givers);
        for (int attempt = 0; attempt < SAMPLE_ATTEMPTS; attempt++) {
            Collections.shuffle(recipients, random);
            Map<String, String> candidate = new HashMap<>();
            for (int i = 0; i < givers.size(); i++) candidate.put(givers.get(i), recipients.get(i));
            if (isValid(givers, exclusions, candidate)) return candidate;
        }
        return minimumChange(givers, exclusions, Map.of());
    }

    /**
     * Valid matching that changes as few of the {@code previous} pairs as possible
     * (min-cost assignment: kept edge costs 0, new edge costs 1).
     */
    public Map<String, String> minimumChange(List<String> participants, Set<Exclusion> exclusions,
                                             Map<String, String> previous) {
        // Independent shuffles randomise which of several equally cheap solutions is chosen.
        List<String> givers = distinct(participants);
        List<String> recipients = new ArrayList<>(givers);
        Collections.shuffle(givers, random);
        Collections.shuffle(recipients, random);
        int n = givers.size();
        long[][] cost = new long[n][n];
        for (int g = 0; g < n; g++) {
            for (int r = 0; r < n; r++) {
                String giver = givers.get(g), recipient = recipients.get(r);
                cost[g][r] = !allowed(giver, recipient, exclusions) ? FORBIDDEN
                        : recipient.equals(previous.get(giver)) ? 0 : 1;
            }
        }
        int[] giverOfRecipient = hungarian(cost);
        Map<String, String> result = new HashMap<>();
        for (int r = 0; r < n; r++) {
            int g = giverOfRecipient[r];
            if (cost[g][r] >= FORBIDDEN) throw hallWitness(givers, exclusions);
            result.put(givers.get(g), recipients.get(r));
        }
        if (!isValid(givers, exclusions, result)) throw new IllegalStateException("Matcher produced an invalid result");
        return result;
    }

    /** Every participant gives once, receives once, never to self or an excluded person. */
    public static boolean isValid(List<String> participants, Set<Exclusion> exclusions, Map<String, String> assignment) {
        Set<String> ids = new HashSet<>(participants);
        if (!assignment.keySet().equals(ids) || !new HashSet<>(assignment.values()).equals(ids)) return false;
        return assignment.entrySet().stream().allMatch(e -> allowed(e.getKey(), e.getValue(), exclusions));
    }

    private static boolean allowed(String giver, String recipient, Set<Exclusion> exclusions) {
        return !giver.equals(recipient) && !exclusions.contains(new Exclusion(giver, recipient));
    }

    private static List<String> distinct(List<String> participants) {
        if (new HashSet<>(participants).size() != participants.size()) throw new IllegalArgumentException("Duplicate participant");
        return new ArrayList<>(participants);
    }

    /** O(n^3) Hungarian algorithm (potentials form). Returns the row matched to each column. */
    private static int[] hungarian(long[][] cost) {
        int n = cost.length;
        long[] u = new long[n + 1], v = new long[n + 1];
        int[] match = new int[n + 1], way = new int[n + 1];
        for (int i = 1; i <= n; i++) {
            match[0] = i;
            int column = 0;
            long[] min = new long[n + 1];
            Arrays.fill(min, Long.MAX_VALUE);
            boolean[] used = new boolean[n + 1];
            do {
                used[column] = true;
                int row = match[column], next = 0;
                long delta = Long.MAX_VALUE;
                for (int j = 1; j <= n; j++) {
                    if (used[j]) continue;
                    long reduced = cost[row - 1][j - 1] - u[row] - v[j];
                    if (reduced < min[j]) { min[j] = reduced; way[j] = column; }
                    if (min[j] < delta) { delta = min[j]; next = j; }
                }
                for (int j = 0; j <= n; j++) {
                    if (used[j]) { u[match[j]] += delta; v[j] -= delta; }
                    else min[j] -= delta;
                }
                column = next;
            } while (match[column] != 0);
            do {
                int previous = way[column];
                match[column] = match[previous];
                column = previous;
            } while (column != 0);
        }
        int[] rows = new int[n];
        for (int j = 1; j <= n; j++) rows[j - 1] = match[j] - 1;
        return rows;
    }

    /** Augmenting paths; the alternating tree of the first unmatched giver is a Hall violator. */
    private ImpossibleMatchException hallWitness(List<String> ids, Set<Exclusion> exclusions) {
        Map<String, String> giverOf = new HashMap<>();
        for (String giver : ids) {
            Set<String> seen = new HashSet<>();
            if (!augment(giver, ids, exclusions, giverOf, seen)) {
                Set<String> givers = new HashSet<>();
                givers.add(giver);
                seen.forEach(r -> givers.add(giverOf.get(r)));
                return new ImpossibleMatchException(givers, seen);
            }
        }
        throw new IllegalStateException("Solver disagreement");
    }

    private boolean augment(String giver, List<String> ids, Set<Exclusion> exclusions,
                            Map<String, String> giverOf, Set<String> seen) {
        for (String recipient : ids) {
            if (!allowed(giver, recipient, exclusions) || !seen.add(recipient)) continue;
            String holder = giverOf.get(recipient);
            if (holder == null || augment(holder, ids, exclusions, giverOf, seen)) {
                giverOf.put(recipient, giver);
                return true;
            }
        }
        return false;
    }
}
