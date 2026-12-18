package com.secretsanta.repository;

import java.util.*;


public interface Store {
    Optional<Map<String, Object>> get(String pk, String sk);

    /** Strongly consistent, ordered by sort key, keys starting with {@code skPrefix}. */
    List<Map<String, Object>> query(String pk, String skPrefix);

    /** Secondary index lookup (eventually consistent on DynamoDB). */
    List<Map<String, Object>> queryIndex(String gsi1pk);

    /** All-or-nothing. Throws {@link ConflictException} if any condition fails. Max 100 writes. */
    void transact(List<Write> writes);

    class ConflictException extends RuntimeException {}

    enum Type { PUT, DELETE, CHECK }

    /** Condition: ifAbsent, or attribute {@code field} must equal {@code expected}. */
    record Write(Type type, String pk, String sk, Map<String, Object> item,
                 boolean ifAbsent, String field, Object expected) {
        public static Write put(Map<String, Object> item) {
            return new Write(Type.PUT, (String) item.get("pk"), (String) item.get("sk"), item, false, null, null);
        }
        public static Write create(Map<String, Object> item) {
            return new Write(Type.PUT, (String) item.get("pk"), (String) item.get("sk"), item, true, null, null);
        }
        public static Write replace(Map<String, Object> item, String field, Object expected) {
            return new Write(Type.PUT, (String) item.get("pk"), (String) item.get("sk"), item, false, field, expected);
        }
        public static Write delete(String pk, String sk) {
            return new Write(Type.DELETE, pk, sk, null, false, null, null);
        }
        public static Write check(String pk, String sk, String field, Object expected) {
            return new Write(Type.CHECK, pk, sk, null, false, field, expected);
        }
    }
}
