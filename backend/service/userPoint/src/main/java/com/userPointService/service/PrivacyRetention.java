package com.userPointService.service;

import com.common.data.user.UserPoint;
import java.time.Instant;
import java.util.Date;
import org.bson.Document;
import static com.mongodb.client.model.Filters.*;
import static com.mongodb.client.model.Updates.combine;
import static com.mongodb.client.model.Updates.pull;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
public class PrivacyRetention {
    private final MongoTemplate mongo;

    public PrivacyRetention(MongoTemplate mongo) {
        this.mongo = mongo;
    }

    @Scheduled(initialDelay = 60000, fixedDelay = 900000)
    public void expire() {
        Instant now = Instant.now();
        // Keep both conditions in the delete so a concurrent renewal wins.
        mongo.remove(Query.query(new Criteria().orOperator(
                Criteria.where("expires").lte(Date.from(now)),
                Criteria.where("last").lte(Date.from(now.minusSeconds(1800))))), "web_sessions");
        mongo.updateMulti(Query.query(Criteria.where("recoveryUntil").lte(Date.from(now))),
                new Update().unset("recoveryDigest").unset("recoveryUntil").unset("recoveryIssued"),
                UserPoint.class);
        expireInvites(Date.from(now));
    }

    private void expireInvites(Date now) {
        var users = mongo.getCollection(mongo.getCollectionName(UserPoint.class));
        var expired = elemMatch("figliLinks", and(eq("check", false), lte("pendingUntil", now)));
        try (var cursor = users.find(expired).projection(new Document("figliLinks", 1)).limit(500).iterator()) {
            while (cursor.hasNext()) {
                var parent = cursor.next();
                for (var link : parent.getList("figliLinks", Document.class)) {
                    if (link == null || !Boolean.FALSE.equals(link.get("check"))
                            || !(link.get("pendingUntil") instanceof Date end) || end.after(now)
                            || !(link.get("email") instanceof String address)) continue;
                    // Re-check the exact deadline and absence of an approved link atomically.
                    var pending = new Document("email", address).append("check", false).append("pendingUntil", end);
                    users.updateOne(and(eq("_id", parent.get("_id")), elemMatch("figliLinks", pending),
                            not(elemMatch("figliLinks", and(eq("email", address), eq("check", true))))),
                            combine(pull("emailFigli", address), pull("figliLinks", pending)));
                }
            }
        }
    }
}
