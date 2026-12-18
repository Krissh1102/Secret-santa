package com.secretsanta.security;

import com.secretsanta.config.AppProperties;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;


@Configuration
public class SecurityConfig {
    @Bean SecurityFilterChain chain(HttpSecurity http, AppProperties props) throws Exception {
        return http
                .csrf(c -> c.disable())   // bearer tokens in headers, no cookies
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .cors(c -> c.configurationSource(cors(props)))
                .authorizeHttpRequests(a -> a.requestMatchers("/health").permitAll()
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll().anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(j -> {}))
                .headers(h -> h.contentTypeOptions(c -> {}).frameOptions(f -> f.deny()))
                .addFilterAfter(new RateLimitFilter(props.rateLimitPerMinute()), BasicAuthenticationFilter.class)
                .build();
    }

    @Bean JwtDecoder jwtDecoder(AppProperties props) {
        var cognito = props.cognito();
        var decoder = NimbusJwtDecoder.withJwkSetUri(cognito.issuer() + "/.well-known/jwks.json").build();
        OAuth2TokenValidator<Jwt> audience = jwt -> cognito.clientId().equals(jwt.getClaimAsString("aud"))
                && "id".equals(jwt.getClaimAsString("token_use"))
                ? OAuth2TokenValidatorResult.success()
                : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Wrong audience or token type", null));
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(cognito.issuer()), audience));
        return decoder;
    }

    private CorsConfigurationSource cors(AppProperties props) {
        var c = new CorsConfiguration();
        c.setAllowedOrigins(List.of(props.corsOrigin()));
        c.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        c.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        c.setMaxAge(3600L);
        var source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", c);
        return source;
    }
}
