package com.secretsanta.config;

import com.secretsanta.matching.Matcher;
import com.secretsanta.repository.DynamoStore;
import com.secretsanta.repository.Store;
import com.secretsanta.service.SecretSantaService;
import java.net.URI;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

@Configuration
public class AppConfig {
    @Bean DynamoDbClient dynamo(AppProperties p) {
        var builder = DynamoDbClient.builder().httpClientBuilder(UrlConnectionHttpClient.builder());
        if (p.dynamodbEndpoint() != null && !p.dynamodbEndpoint().isBlank()) {
            builder.endpointOverride(URI.create(p.dynamodbEndpoint())).region(Region.of(p.cognito().region()));
        }
        return builder.build();
    }
    @Bean Store store(DynamoDbClient client, AppProperties p) { return new DynamoStore(client, p.table()); }
    @Bean Clock clock() { return Clock.systemUTC(); }
    @Bean SecretSantaService service(Store store, Clock clock) { return new SecretSantaService(store, new Matcher(), clock); }
}
