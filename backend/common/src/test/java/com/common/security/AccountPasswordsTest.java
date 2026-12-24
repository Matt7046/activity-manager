package com.common.security;

import com.common.mail.EmailHtmlTemplates;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class AccountPasswordsTest {
    @Test void migrateWithoutRecoveringPasswords() {
        String wrapped = AccountPasswords.protectLegacy("oldfixture");
        assertTrue(AccountPasswords.legacy(wrapped));
        assertTrue(AccountPasswords.matches("fixture", wrapped, s -> "old" + s));
        assertFalse(AccountPasswords.matches("other", wrapped, s -> "old" + s));
        assertThrows(IllegalArgumentException.class, () -> AccountPasswords.protectLegacy(wrapped));
        assertThrows(IllegalArgumentException.class, () -> AccountPasswords.protectLegacy(""));
    }
    @Test void newPasswordsHaveIndependentSaltsAndNoLegacyFallback() {
        String raw = "private fixture".repeat(7);
        String hash = AccountPasswords.hash(raw);
        assertNotEquals(hash, AccountPasswords.hash(raw));
        assertTrue(AccountPasswords.matches(raw, hash, s -> fail()));
        assertFalse(AccountPasswords.matches(raw + "x", hash, s -> fail()));
    }

    @Test void compareLegacyOnlyForNonemptyCredentials() {
        assertTrue(AccountPasswords.matches("sample", "oldsample", s -> "old" + s));
        assertFalse(AccountPasswords.matches("other", "oldsample", s -> "old" + s));
        assertFalse(AccountPasswords.matches("other", null, s -> fail()));
        assertFalse(AccountPasswords.matches("", "old", s -> fail()));
        assertFalse(AccountPasswords.matches("abc", "{unknown}", s -> fail()));
    }

    @Test void onlyTrustedLinksBecomeClickable() {
        String code = AccountPasswords.issueCode();
        assertNotEquals(code, AccountPasswords.issueCode());
        assertTrue(code.matches("[A-Za-z0-9_-]{43}"));
        assertEquals(64, AccountPasswords.digest(code).length());
        String html = EmailHtmlTemplates.serviceEmail("Test", "https://activity-manager.colorsdev.tech/recover#" + code);
        assertTrue(html.contains("href="));
        assertFalse(EmailHtmlTemplates.serviceEmail("<unsafe>", "<a href='test'>").contains("<a "));
    }
}
