package com.secretsanta.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("secretsanta")
public record AppProperties(String table, Cognito cognito, String corsOrigin, int rateLimitPerMinute, String dynamodbEndpoint) {
    public record Cognito(String region, String userPoolId, String clientId) {
        public String issuer() { return "https://cognito-idp." + region + ".amazonaws.com/" + userPoolId; }
    }
}
