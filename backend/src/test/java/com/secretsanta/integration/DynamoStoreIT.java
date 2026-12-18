package com.secretsanta.integration;

import static org.junit.jupiter.api.Assertions.*;

import com.amazonaws.services.dynamodbv2.local.main.ServerRunner;
import com.amazonaws.services.dynamodbv2.local.server.DynamoDBProxyServer;
import com.secretsanta.exception.ApiException;
import com.secretsanta.matching.Matcher;
import com.secretsanta.repository.DynamoStore;
import com.secretsanta.repository.Store;
import com.secretsanta.service.SecretSantaService;
import com.secretsanta.service.Views;
import java.net.URI;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import software.amazon.awssdk.auth.credentials.*;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;


class DynamoStoreIT {
    static DynamoDBProxyServer server;
    static DynamoDbClient db;
    SecretSantaService service;
    String group;
    String tableName;

    @BeforeAll static void start() throws Exception {
        server = ServerRunner.createServerFromCommandLineArgs(new String[]{"-inMemory", "-port", "8123"});
        server.start();
        db = DynamoDbClient.builder().endpointOverride(URI.create("http://localhost:8123")).region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("x", "x"))).build();
    }
    @AfterAll static void stop() throws Exception { server.stop(); }

    @BeforeEach void table() {
        String name = tableName = "t" + System.nanoTime();
        db.createTable(CreateTableRequest.builder().tableName(name).billingMode(BillingMode.PAY_PER_REQUEST)
                .attributeDefinitions(attr("pk"), attr("sk"), attr("gsi1pk"), attr("gsi1sk"))
                .keySchema(key("pk", KeyType.HASH), key("sk", KeyType.RANGE))
                .globalSecondaryIndexes(GlobalSecondaryIndex.builder().indexName("gsi1")
                        .keySchema(key("gsi1pk", KeyType.HASH), key("gsi1sk", KeyType.RANGE))
                        .projection(Projection.builder().projectionType(ProjectionType.ALL).build()).build()).build());
        service = new SecretSantaService(new DynamoStore(db, name), new Matcher(),
                Clock.fixed(Instant.parse("2026-12-01T00:00:00Z"), ZoneOffset.UTC));
        var created = service.createGroup("org", new SecretSantaService.CreateGroup("G", "", 500, "INR", "2026-12-24", "2026-12-10", "", "Org", "Pune"));
        group = created.groupId();
        for (String u : List.of("a", "b", "c", "d")) service.join(u, group, created.inviteCode(), u, "X");
    }
    static AttributeDefinition attr(String n) { return AttributeDefinition.builder().attributeName(n).attributeType(ScalarAttributeType.S).build(); }
    static KeySchemaElement key(String n, KeyType t) { return KeySchemaElement.builder().attributeName(n).keyType(t).build(); }

    @Test void drawAndDropoutAgainstRealDynamo() {
        service.setLocked("org", group, true);
        service.draw("org", group);
        Set<String> recipients = new HashSet<>();
        for (String u : List.of("org", "a", "b", "c", "d")) recipients.add(service.myAssignment(u, group).recipient().userId());
        assertEquals(5, recipients.size());
        assertEquals(2, service.dropout("org", group, "c", 1));
        assertThrows(ApiException.class, () -> service.myAssignment("c", group));
    }
    @Test void concurrentDropoutsCommitOnce() throws Exception {
        service.setLocked("org", group, true);
        service.draw("org", group);
        try (var pool = Executors.newFixedThreadPool(2)) {
            var results = pool.invokeAll(List.<Callable<Long>>of(() -> service.dropout("org", group, "a", 1), () -> service.dropout("org", group, "b", 1)));
            long ok = results.stream().filter(f -> { try { f.get(); return true; } catch (Exception e) { return false; } }).count();
            assertEquals(1, ok);
        }
        assertEquals(2, service.getGroup("org", group).assignmentVersion());
    }
    @Test void failedConditionRollsBackEverything() {
        var store = new DynamoStore(db, tableName);
        var item = new HashMap<String, Object>(Map.of("pk", "P", "sk", "S", "v", 1L));
        store.transact(List.of(Store.Write.create(item)));
        var other = new HashMap<String, Object>(Map.of("pk", "P", "sk", "OTHER", "v", 1L));
        assertThrows(Store.ConflictException.class, () -> store.transact(List.of(Store.Write.create(other), Store.Write.create(item))));
        assertTrue(store.get("P", "OTHER").isEmpty(), "first write must not survive a failed transaction");
    }
}
