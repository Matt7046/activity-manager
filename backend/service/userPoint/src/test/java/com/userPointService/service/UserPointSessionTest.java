package com.userPointService.service;

import com.common.configurations.config.BrowserSessions;
import com.common.configurations.encrypt.EncryptDecryptConverter;
import com.common.data.user.UserPoint;
import com.mongodb.client.result.UpdateResult;
import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class UserPointSessionTest {
    @Test
    void bothPasswordChangesInvalidateSessionsUsingTheNormalizedOwner() {
        var mongo = mock(MongoTemplate.class);
        var converter = mock(EncryptDecryptConverter.class);
        var service = new UserPointService();
        ReflectionTestUtils.setField(service, "mongo", mongo);
        ReflectionTestUtils.setField(service, "encryptDecryptConverter", converter);
        UserPoint user = new UserPoint();
        user.setEmail("stored-id");
        user.setEmailUserCurrent("stored-id");
        when(converter.safeDecrypt("stored-id")).thenReturn("Owner@example.invalid");
        when(mongo.updateFirst(any(Query.class), any(Update.class), eq(UserPoint.class)))
                .thenReturn(UpdateResult.acknowledged(1, 1L, null));
        when(mongo.exists(any(Query.class), eq(UserPoint.class))).thenReturn(true);
        when(mongo.findAndModify(any(Query.class), any(Update.class), eq(UserPoint.class))).thenReturn(user);
        try (var sessions = mockStatic(BrowserSessions.class)) {
            service.saveUserPassword(user, "synthetic-only-01");
            sessions.verify(() -> BrowserSessions.invalidate(mongo, "owner@example.invalid"));
            assertTrue(service.completeRecovery("a".repeat(43), "synthetic-only-02"));
            sessions.verify(() -> BrowserSessions.invalidate(mongo, "owner@example.invalid"), times(2));
        }
    }
}
