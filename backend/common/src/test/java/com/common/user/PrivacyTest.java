package com.common.user;

import com.common.mail.EmailHtmlTemplates;
import com.common.data.user.UserPoint;
import com.common.configurations.encrypt.EncryptDecryptConverter;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import static org.mockito.Mockito.*;
import com.common.structure.exception.BadRequestException;
import com.common.structure.messages.ImageMessages;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;

class PrivacyTest {
    @Test void newAndExistingInvitesProvideInformation() {
        String link = "https://activity-manager.colorsdev.tech/recover#" + "a".repeat(43);
        for (String message : new String[]{link, "Invito da <test>"}) {
            String html = EmailHtmlTemplates.serviceEmail("Invito famiglia", message);
            assertTrue(html.contains("https://colorsdev.tech/privacy/"));
            assertTrue(html.contains("opporti"));
            assertTrue(html.contains("senza registrarti"));
            assertFalse(html.contains("<test>"));
            if (message.equals(link)) assertTrue(html.contains(link));
        }
        assertFalse(EmailHtmlTemplates.serviceEmail("Recupero", link).contains("legittimo interesse"));
    }

    @Test void uploadIsStableAndIndependentOfEmail() {
        var slots = new UserPointImageSlots();
        var converter = mock(EncryptDecryptConverter.class);
        var mongo = mock(MongoTemplate.class);
        ReflectionTestUtils.setField(slots, "mongo", mongo);
        ReflectionTestUtils.setField(slots, "encryptDecryptConverter", converter);
        String email = "demo@example.invalid";
        when(converter.safeDecrypt(email)).thenReturn(email);
        when(converter.storageForm(email)).thenReturn("stored-id");
        var user = new UserPoint();
        user.setImageNamespace(java.util.UUID.randomUUID().toString());
        when(mongo.findOne(any(Query.class), eq(UserPoint.class))).thenReturn(user);
        String id = slots.buildPublicId(email, "1");
        assertEquals(id, slots.buildPublicId(email, "1"));
        assertNotEquals(id, slots.buildPublicId(email, "2"));
        assertFalse(id.contains("demo"));
        assertFalse(id.contains("example.invalid"));
    }

    @Test void onlyTheOwnersOpaqueSlotCanBeSaved() {
        UserPointImageSlots slots = new UserPointImageSlots();
        ReflectionTestUtils.setField(slots, "imageMessages", new ImageMessages("missing", "bad", "email"));
        String owner = java.util.UUID.randomUUID().toString();
        String other = java.util.UUID.randomUUID().toString();
        String path = "v12/" + UserPointImageSlots.publicId(owner, "1") + ".png";
        assertEquals(path, slots.validatedPath(owner, "1", path));
        assertThrows(BadRequestException.class, () -> slots.validatedPath(owner, "0", path));
        assertThrows(BadRequestException.class, () -> slots.validatedPath(other, "1", path));
        assertThrows(BadRequestException.class, () -> slots.validatedPath(owner, "1", path + "/a"));
        String old = "v12/userpoint/demo_example.invalid/1.png";
        assertEquals(old, slots.normalizeStoragePath(old));
        assertThrows(BadRequestException.class, () -> slots.validatedPath(owner, "1", old));
    }
}
