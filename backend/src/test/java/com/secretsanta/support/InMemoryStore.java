package com.secretsanta.support;

import com.secretsanta.repository.Store;
import java.util.*;


public class InMemoryStore implements Store {
    private final TreeMap<String, Map<String, Object>> items = new TreeMap<>();
    public volatile Runnable beforeTransact = () -> {};

    private static String key(String pk, String sk) { return pk + "\u0000" + sk; }

    @Override public synchronized Optional<Map<String, Object>> get(String pk, String sk) {
        return Optional.ofNullable(items.get(key(pk, sk))).map(HashMap::new);
    }
    @Override public synchronized List<Map<String, Object>> query(String pk, String prefix) {
        return items.entrySet().stream().filter(e -> e.getKey().startsWith(key(pk, prefix)))
                .<Map<String, Object>>map(e -> new HashMap<>(e.getValue())).toList();
    }
    @Override public synchronized List<Map<String, Object>> queryIndex(String gsi1pk) {
        return items.values().stream().filter(i -> gsi1pk.equals(i.get("gsi1pk")))
                .<Map<String, Object>>map(HashMap::new).toList();
    }
    @Override public void transact(List<Write> writes) {
        beforeTransact.run();
        apply(writes);
    }
    private synchronized void apply(List<Write> writes) {
        if (writes.size() > 100) throw new IllegalArgumentException("Over the DynamoDB transaction limit");
        Set<String> touched = new HashSet<>();
        for (Write w : writes) {
            if (!touched.add(key(w.pk(), w.sk()))) throw new IllegalArgumentException("Item written twice: " + w.sk());
            Map<String, Object> current = items.get(key(w.pk(), w.sk()));
            if (w.ifAbsent() && current != null) throw new ConflictException();
            if (w.field() != null && (current == null || !w.expected().equals(current.get(w.field())))) throw new ConflictException();
        }
        for (Write w : writes) {
            if (w.type() == Type.PUT) items.put(key(w.pk(), w.sk()), new HashMap<>(w.item()));
            else if (w.type() == Type.DELETE) items.remove(key(w.pk(), w.sk()));
        }
    }
}
