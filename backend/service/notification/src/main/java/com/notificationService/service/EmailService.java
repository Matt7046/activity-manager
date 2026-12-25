package com.notificationService.service;

import com.common.security.AccountPasswords;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import java.util.Date;
import java.time.Instant;
import com.common.configurations.config.EmailAuthService;
import com.common.configurations.encrypt.EncryptDecryptConverter;
import com.common.data.user.UserPoint;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class EmailService {

    @Autowired
    private EmailAuthService mailSenderService;
    @Autowired
    private MongoTemplate mongo;

    private void sendLink(String encryptedEmail, boolean invitation) {
        if (encryptedEmail == null || encryptedEmail.isBlank()) return;
        Instant now = Instant.now();
        Criteria available = new Criteria().orOperator(Criteria.where("recoveryIssued").exists(false),
                Criteria.where("recoveryIssued").lt(Date.from(now.minusSeconds(90))));
        Query query = Query.query(Criteria.where("email").is(encryptedEmail).and("status").is(1))
                .addCriteria(available);
        String code = AccountPasswords.issueCode();
        Update update = new Update().set("recoveryDigest", AccountPasswords.digest(code))
                .set("recoveryIssued", Date.from(now)).set("recoveryUntil", Date.from(now.plusSeconds(1200)));
        if (mongo.updateFirst(query, update, UserPoint.class).getModifiedCount() == 1) {
            mailSenderService.sendEmail(encryptDecryptConverter.decrypt(encryptedEmail),
                    invitation ? "Invito famiglia" : "Imposta la password di Activity Manager",
                    "https://activity-manager.colorsdev.tech/recover#" + code);
        }
    }

    @Autowired
    private EncryptDecryptConverter encryptDecryptConverter;

    @Transactional
    public UserPoint sendPasswordEmailChild(UserPoint userPoint, List<UserPoint> userChild,
            List<String> addedChildEmailsPlain) {
        if (userChild != null && !userChild.isEmpty()) {
            userChild.forEach(child -> sendLink(child.getEmail(), true));
        }
        List<String> parentSummary = addedChildEmailsPlain;
        if ((parentSummary == null || parentSummary.isEmpty()) && userChild != null && !userChild.isEmpty()) {
            parentSummary = userChild.stream().map(c -> encryptDecryptConverter.decrypt(c.getEmail())).toList();
        }
        if (parentSummary != null && !parentSummary.isEmpty()) {
            try {
                String parentEmail = encryptDecryptConverter.decrypt(userPoint.getEmail());
                String body = "Hai aggiunto i seguenti figli al tuo account: " + String.join(", ", parentSummary);
                mailSenderService.sendEmail(parentEmail, "Conferma aggiunta figli", body);

                Set<String> newlyCreatedChildEmails = new HashSet<>();
                if (userChild != null) {
                    userChild.forEach(c -> newlyCreatedChildEmails.add(encryptDecryptConverter.decrypt(c.getEmail())));
                }
                for (String childEmail : parentSummary) {
                    if (!newlyCreatedChildEmails.contains(childEmail)) {
                        String inviteBody = "L'utente " + parentEmail
                                + " ti ha aggiunto come figlio. Accedi all'applicazione per confermare il collegamento.";
                        mailSenderService.sendEmail(childEmail, "Invito famiglia", inviteBody);
                    }
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }
        return userPoint;
    }

    @Transactional
    public UserPoint sendPasswordEmail(UserPoint userPoint) {
        sendLink(userPoint.getEmail(), false);
        return userPoint;
    }
}
