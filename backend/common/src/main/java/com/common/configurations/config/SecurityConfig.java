package com.common.configurations.config;



import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.security.web.server.csrf.CsrfWebFilter;
import org.springframework.security.web.server.savedrequest.NoOpServerRequestCache;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatcher;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatchers;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import java.util.List;

import com.common.configurations.structure.PropertiesKey;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Autowired(required = false)
    BrowserSessions browserSessions;

    @Autowired
    PropertiesKey propertiesKey;

    @Value("${app.address1}")
    private String address1;

    @Value("${app.address2}")
    private String address2;

    @Value("${app.address3}")
    private String address3;

    @Value("${app.page.address.home}")
    private String homeAddress;

    @Value("${app.page.address.token}")
    private String tokenAddress;

    @Value("${app.page.address.policy}")
    private String policyAddress;

    @Value("${app.page.address.login}")
    private String loginAddress;

    @Value("${app.page.address.all}")
    private String allAddress;

    @Value("${app.page.address.webSocket}")
    private String webSocketAddress;

    @Value("${app.page.address.sitemap}")
    private String sitemapAddress;

    @Value("${app.page.address.register}")
    private String registerAddress;

    @Value("${app.page.address.reset.password}")
    private String resetPasswordAddress;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(address1, address2, address3));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("*"));
        configuration.setAllowCredentials(false);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public SecurityWebFilterChain springSecurityFilterChain(ServerHttpSecurity http) {
        ServerWebExchangeMatcher publicJsonEndpoints = ServerWebExchangeMatchers.pathMatchers(
                HttpMethod.POST, tokenAddress, loginAddress, registerAddress, resetPasswordAddress);
        http
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .requestCache(cache -> cache.requestCache(NoOpServerRequestCache.getInstance()))
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)
                .authorizeExchange(exchanges -> exchanges
                        .pathMatchers(policyAddress).permitAll()
                        .pathMatchers(homeAddress).permitAll()
                        .pathMatchers(tokenAddress).permitAll()
                        .pathMatchers(webSocketAddress).permitAll()
                        .pathMatchers(loginAddress).permitAll()
                        .pathMatchers(registerAddress).permitAll()
                        .pathMatchers(resetPasswordAddress).permitAll()
                        .pathMatchers(sitemapAddress).permitAll()
                        .pathMatchers(HttpMethod.OPTIONS, allAddress).permitAll()
                        .anyExchange().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .bearerTokenConverter(exchange -> {
                            // Internal service calls continue to use a signed bearer.
                            if (exchange.getRequest().getHeaders().containsKey(HttpHeaders.AUTHORIZATION)) {
                                return new org.springframework.security.oauth2.server.resource.web.server.authentication
                                        .ServerBearerTokenAuthenticationConverter().convert(exchange);
                            }
                            if (browserSessions == null || tokenAddress.equals(exchange.getRequest().getPath().value()))
                                return reactor.core.publisher.Mono.empty();
                            return browserSessions.resolve(exchange)
                                    .map(org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken::new);
                        })
                        .jwt(Customizer.withDefaults()))
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .csrf(csrf -> csrf.requireCsrfProtectionMatcher(exchange ->
                        CsrfWebFilter.DEFAULT_CSRF_MATCHER.matches(exchange).flatMap(match -> {
                            if (!match.isMatch()) {
                                return ServerWebExchangeMatcher.MatchResult.notMatch();
                            }
                            HttpHeaders headers = exchange.getRequest().getHeaders();
                            String origin = headers.getOrigin();
                            if (origin != null && !List.of(address1, address2, address3).contains(origin))
                                return ServerWebExchangeMatcher.MatchResult.match();
                            if (exchange.getRequest().getCookies().containsKey(BrowserSessions.COOKIE)
                                    && headers.getFirst(HttpHeaders.AUTHORIZATION) == null) {
                                if (origin != null && origin.equals(address3)
                                        && "1".equals(headers.getFirst("X-Colors-App"))) {
                                    return ServerWebExchangeMatcher.MatchResult.notMatch();
                                }
                                return ServerWebExchangeMatcher.MatchResult.match();
                            }
                            // Bearer credentials are sent explicitly in a non-safelisted header,
                            // and Spring must still validate them on every protected request.
                            String authorization = headers.getFirst(HttpHeaders.AUTHORIZATION);
                            if (authorization != null && authorization.regionMatches(true, 0, "Bearer ", 0, 7)
                                    && !authorization.substring(7).isBlank()) {
                                return ServerWebExchangeMatcher.MatchResult.notMatch();
                            }
                            // The four public endpoints only accept JSON DTOs. A browser cannot
                            // send application/json cross-origin without the configured CORS check.
                            // Simple form/text requests still require a real Spring CSRF token.
                            MediaType contentType = headers.getContentType();
                            if (contentType != null && MediaType.APPLICATION_JSON.includes(contentType)) {
                                return publicJsonEndpoints.matches(exchange).flatMap(publicEndpoint ->
                                        publicEndpoint.isMatch()
                                                ? ServerWebExchangeMatcher.MatchResult.notMatch()
                                                : ServerWebExchangeMatcher.MatchResult.match());
                            }
                            return ServerWebExchangeMatcher.MatchResult.match();
                        })));

        return http.build();
    }

    @Bean
    public ReactiveJwtDecoder jwtDecoder() {
        return NimbusReactiveJwtDecoder.withSecretKey(propertiesKey.getSecretKey()).build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
