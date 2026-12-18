package com.secretsanta.repository;

import java.util.*;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

public class DynamoStore implements Store {
    private final DynamoDbClient db;
    private final String table;

    public DynamoStore(DynamoDbClient db, String table) { this.db = db; this.table = table; }

    @Override public Optional<Map<String, Object>> get(String pk, String sk) {
        var response = db.getItem(GetItemRequest.builder().tableName(table).consistentRead(true).key(key(pk, sk)).build());
        return response.hasItem() && !response.item().isEmpty() ? Optional.of(fromItem(response.item())) : Optional.empty();
    }

    @Override public List<Map<String, Object>> query(String pk, String prefix) {
        List<Map<String, Object>> out = new ArrayList<>();
        Map<String, AttributeValue> start = null;
        do {
            var response = db.query(QueryRequest.builder().tableName(table).consistentRead(true)
                    .keyConditionExpression("pk = :p AND begins_with(sk, :s)")
                    .expressionAttributeValues(Map.of(":p", s(pk), ":s", s(prefix))).exclusiveStartKey(start).build());
            response.items().forEach(i -> out.add(fromItem(i)));
            start = response.hasLastEvaluatedKey() ? response.lastEvaluatedKey() : null;
        } while (start != null);
        return out;
    }

    @Override public List<Map<String, Object>> queryIndex(String gsi1pk) {
        List<Map<String, Object>> out = new ArrayList<>();
        Map<String, AttributeValue> start = null;
        do {
            var response = db.query(QueryRequest.builder().tableName(table).indexName("gsi1")
                    .keyConditionExpression("gsi1pk = :p").expressionAttributeValues(Map.of(":p", s(gsi1pk)))
                    .exclusiveStartKey(start).build());
            response.items().forEach(i -> out.add(fromItem(i)));
            start = response.hasLastEvaluatedKey() ? response.lastEvaluatedKey() : null;
        } while (start != null);
        return out;
    }

    @Override public void transact(List<Write> writes) {
        List<TransactWriteItem> actions = new ArrayList<>();
        for (Write w : writes) {
            String condition = null;
            Map<String, String> names = null;
            Map<String, AttributeValue> values = null;
            if (w.ifAbsent()) condition = "attribute_not_exists(pk)";
            else if (w.field() != null) {
                condition = "#f = :e";
                names = Map.of("#f", w.field());
                values = Map.of(":e", toValue(w.expected()));
            }
            actions.add(switch (w.type()) {
                case PUT -> {
                    var put = Put.builder().tableName(table).item(toItem(w.item()));
                    if (condition != null) put.conditionExpression(condition);
                    if (names != null) put.expressionAttributeNames(names).expressionAttributeValues(values);
                    yield TransactWriteItem.builder().put(put.build()).build();
                }
                case DELETE -> TransactWriteItem.builder().delete(Delete.builder().tableName(table).key(key(w.pk(), w.sk())).build()).build();
                case CHECK -> TransactWriteItem.builder().conditionCheck(ConditionCheck.builder().tableName(table)
                        .key(key(w.pk(), w.sk())).conditionExpression(condition)
                        .expressionAttributeNames(names).expressionAttributeValues(values).build()).build();
            });
        }
        try {
            db.transactWriteItems(TransactWriteItemsRequest.builder().transactItems(actions).build());
        } catch (TransactionCanceledException | TransactionConflictException e) {
            // A failed condition, or another transaction touching the same item at the same moment.
            throw new ConflictException();
        }
    }

    private static Map<String, AttributeValue> key(String pk, String sk) { return Map.of("pk", s(pk), "sk", s(sk)); }
    private static AttributeValue s(String v) { return AttributeValue.fromS(v); }

    static Map<String, AttributeValue> toItem(Map<String, Object> m) {
        Map<String, AttributeValue> out = new HashMap<>();
        m.forEach((k, v) -> out.put(k, toValue(v)));
        return out;
    }
    static AttributeValue toValue(Object v) {
        if (v instanceof String s) return AttributeValue.fromS(s);
        if (v instanceof Number n) return AttributeValue.fromN(String.valueOf(n.longValue()));
        if (v instanceof Boolean b) return AttributeValue.fromBool(b);
        if (v instanceof List<?> l) return AttributeValue.fromL(l.stream().map(DynamoStore::toValue).toList());
        throw new IllegalArgumentException("Unsupported attribute type " + v.getClass());
    }
    static Map<String, Object> fromItem(Map<String, AttributeValue> item) {
        Map<String, Object> out = new HashMap<>();
        item.forEach((k, v) -> out.put(k, fromValue(v)));
        return out;
    }
    static Object fromValue(AttributeValue v) {
        if (v.s() != null) return v.s();
        if (v.n() != null) return Long.parseLong(v.n());
        if (v.bool() != null) return v.bool();
        if (v.hasL()) return v.l().stream().map(DynamoStore::fromValue).toList();
        throw new IllegalArgumentException("Unsupported attribute type");
    }
}
