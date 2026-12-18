package com.secretsanta.matching;

import java.util.Set;

public class ImpossibleMatchException extends RuntimeException {
    private final transient Set<String> givers;
    private final transient Set<String> recipients;

    public ImpossibleMatchException(Set<String> givers, Set<String> recipients) {
        super("No valid draw exists with the current exclusions");
        this.givers = Set.copyOf(givers);
        this.recipients = Set.copyOf(recipients);
    }
    public Set<String> givers() { return givers; }
    public Set<String> recipients() { return recipients; }
}
