package com.common.configurations.config;

import com.common.security.AccountPasswords;
import com.common.security.EmailNormalization;

import com.common.configurations.structure.JwtUtil;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.ReturnDocument;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.HttpCookie;
import org.springframework.http.ResponseCookie;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import static com.mongodb.client.model.Filters.*;
import static com.mongodb.client.model.Updates.set;

/** One session store shared by all services. Only the opaque random cookie leaves the server. */
@Component
public class BrowserSessions {
    static final String STORE = "web_sessions";
    public static final String COOKIE = "__Host-activity-session";
    private final MongoTemplate mongo;
    private final JwtUtil issuer;
    private static final Duration ABSOLUTE = Duration.ofHours(8);
    private static final Duration IDLE = Duration.ofMinutes(30);

    public BrowserSessions(MongoTemplate mongo, JwtUtil issuer) {
        this.mongo = mongo;
        this.issuer = issuer;
    }

    private static ResponseCookie cookie(String token, Duration age) {
        return ResponseCookie.from(COOKIE, token).httpOnly(true).secure(true).sameSite("Strict")
                .path("/").maxAge(age).build();
    }

    private static String id(ServerWebExchange exchange) {
        HttpCookie cookie = exchange.getRequest().getCookies().getFirst(COOKIE);
        if (cookie == null || !cookie.getValue().matches("[A-Za-z0-9_-]{43}")) return null;
        return AccountPasswords.digest(cookie.getValue());
    }

    public Mono<Void> issue(ServerWebExchange exchange, String subject) {
        return Mono.fromRunnable(() -> {
            String email = EmailNormalization.normalize(subject);
            if (email == null || email.isBlank()) throw new IllegalArgumentException("Account required");
            String old = id(exchange);
            String token = AccountPasswords.issueCode();
            Instant now = Instant.now();
            var store = mongo.getCollection(STORE);
            store.insertOne(new Document("_id", AccountPasswords.digest(token))
                    .append("owner", email).append("last", Date.from(now))
                    .append("expires", Date.from(now.plus(ABSOLUTE))));
            if (old != null) store.deleteOne(eq("_id", old));
            exchange.getResponse().addCookie(cookie(token, ABSOLUTE));
            exchange.getResponse().getHeaders().setCacheControl("no-store");
        }).subscribeOn(Schedulers.boundedElastic()).then();
    }

    public Mono<String> resolve(ServerWebExchange exchange) {
        String digest = id(exchange);
        if (digest == null) return Mono.empty();
        return Mono.fromCallable(() -> {
            Instant now = Instant.now();
            Document row = mongo.getCollection(STORE).findOneAndUpdate(
                and(eq("_id", digest), gt("expires", Date.from(now)),
                        gt("last", Date.from(now.minus(IDLE)))),
                set("last", Date.from(now)),
                new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER));
            return row == null ? null : issuer.generateToken(row.getString("owner"));
        }).subscribeOn(Schedulers.boundedElastic());
    }

    public Mono<Void> revoke(ServerWebExchange exchange, boolean all) {
        return Mono.fromRunnable(() -> {
            var store = mongo.getCollection(STORE);
            String digest = id(exchange);
            if (digest != null) {
                Document current = store.findOneAndDelete(eq("_id", digest));
                if (all && current != null) invalidate(mongo, current.getString("owner"));
            }
            exchange.getResponse().addCookie(cookie("", Duration.ZERO));
            exchange.getResponse().getHeaders().setCacheControl("no-store");
        }).subscribeOn(Schedulers.boundedElastic()).then();
    }

    public static void invalidate(MongoTemplate mongo, String email) {
        if (email == null || email.isBlank()) throw new IllegalArgumentException("Account required");
        mongo.getCollection(STORE).deleteMany(eq("owner", EmailNormalization.normalize(email)));
    }
}
