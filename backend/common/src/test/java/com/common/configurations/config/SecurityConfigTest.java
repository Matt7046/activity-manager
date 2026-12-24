package com.common.configurations.config;


import com.common.configurations.structure.PropertiesKey;
import com.common.configurations.structure.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.config.EnableWebFlux;

@ExtendWith(SpringExtension.class)
@ContextConfiguration(classes = SecurityConfigTest.TestConfig.class)
@TestPropertySource(properties = {
        "app.address1=https://trusted.example",
        "app.address2=https://second.example",
        "app.address3=https://third.example",
        "app.page.address.home=/home",
        "app.page.address.token=/api/auth/token",
        "app.page.address.policy=/policy",
        "app.page.address.login=/api/userpoint/dati/login",
        "app.page.address.all=/**",
        "app.page.address.webSocket=/ws/**",
        "app.page.address.sitemap=/sitemap.xml",
        "app.page.address.register=/api/userpoint/dati/user",
        "app.page.address.reset.password=/api/userpoint/dati/user/reset/password",
        "app.secret.key=unit-test-only-not-a-real-signing-key",
        "app.secret.crypt.key=unit-test-only-not-a-real-key",
        "app.algorithm1=AES",
        "app.algorithm2=HmacSHA256"
})
class SecurityConfigTest {

    @Configuration
    @EnableWebFlux
    @Import({SecurityConfig.class, PropertiesKey.class, JwtUtil.class, TestController.class})
    static class TestConfig {
    }

    @RestController
    static class TestController {
        @PostMapping({"/api/auth/token", "/api/userpoint/dati/login", "/api/userpoint/dati/user", "/api/userpoint/dati/user/reset/password"})
        String login(@RequestBody String body) { return "login-ok"; }
        @PostMapping("/api/protected")
        String protectedRequest(@RequestBody String body) { return "protected-ok"; }
    }

    @Autowired ApplicationContext context;
    @Autowired JwtUtil tokens;
    WebTestClient client;

    @Test void cookieRequiresTrustedOriginAndAppHeader() {
        for (String origin : java.util.List.of("https://third.example", "https://other.invalid")) {
            client.post().uri("/api/auth/token").cookie(BrowserSessions.COOKIE, "fixture")
                    .header(HttpHeaders.ORIGIN, origin).contentType(MediaType.APPLICATION_JSON)
                    .bodyValue("{}").exchange().expectStatus().isForbidden();
        }
        client.post().uri("/api/auth/token").cookie(BrowserSessions.COOKIE, "fixture")
                .header(HttpHeaders.ORIGIN, "https://third.example").header("X-Colors-App", "1")
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{}")
                .exchange().expectStatus().isOk();
    }

    @BeforeEach
    void setup() {
        client = WebTestClient.bindToApplicationContext(context).configureClient().baseUrl("https://api.example").build();
    }

    @Test
    void publicJsonLoginDoesNotNeedSessionOrCsrfCookie() {
        for (String endpoint : new String[]{"/api/auth/token", "/api/userpoint/dati/login",
                "/api/userpoint/dati/user", "/api/userpoint/dati/user/reset/password"}) {
            client.post().uri(endpoint)
                    .header(HttpHeaders.ORIGIN, "https://trusted.example")
                    .contentType(MediaType.APPLICATION_JSON).bodyValue("{}")
                    .exchange().expectStatus().isOk()
                    .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "https://trusted.example")
                    .expectHeader().doesNotExist(HttpHeaders.SET_COOKIE)
                    .expectHeader().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS)
                    .expectBody(String.class).isEqualTo("login-ok");
        }
    }

    @Test
    void simpleBrowserPostToPublicLoginRequiresCsrf() {
        client.post().uri("/api/auth/token")
                .contentType(MediaType.TEXT_PLAIN).bodyValue("{}")
                .exchange().expectStatus().isForbidden();
    }

    @Test
    void hostileOriginCannotUsePublicJsonExemption() {
        client.post().uri("/api/auth/token")
                .header(HttpHeaders.ORIGIN, "https://hostile.example")
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{}")
                .exchange().expectStatus().isForbidden();
    }

    @Test
    void corsPreflightAllowsOnlyConfiguredOrigins() {
        client.options().uri("/api/protected")
                .header(HttpHeaders.ORIGIN, "https://trusted.example")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,content-type")
                .exchange().expectStatus().isOk()
                .expectHeader().valueEquals(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "https://trusted.example")
                .expectHeader().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS);
        client.options().uri("/api/protected")
                .header(HttpHeaders.ORIGIN, "https://hostile.example")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "authorization,content-type")
                .exchange().expectStatus().isForbidden();
    }

    @Test
    void protectedMutationRequiresAValidBearerOnEveryRequest() {
        String jwt = tokens.generateToken("test@example.invalid");
        client.post().uri("/api/protected").headers(h -> h.setBearerAuth(jwt))
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{}")
                .exchange().expectStatus().isOk()
                .expectHeader().doesNotExist(HttpHeaders.SET_COOKIE)
                .expectBody(String.class).isEqualTo("protected-ok");
        client.post().uri("/api/protected")
                .cookie("SESSION", "untrusted-cookie")
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{}")
                .exchange().expectStatus().isForbidden();
        client.post().uri("/api/protected").headers(h -> h.setBearerAuth("invalid"))
                .contentType(MediaType.APPLICATION_JSON).bodyValue("{}")
                .exchange().expectStatus().isUnauthorized();
    }
}
