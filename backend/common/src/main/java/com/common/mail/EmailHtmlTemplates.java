package com.common.mail;

import org.springframework.web.util.HtmlUtils;

public final class EmailHtmlTemplates {
    private EmailHtmlTemplates() {}

    public static String serviceEmail(String subject, String message) {
        String body = HtmlUtils.htmlEscape(message);
        if (message.matches("https://activity-manager[.]colorsdev[.]tech/recover#[A-Za-z0-9_-]{43}")) {
            body = "<a href='" + body + "'>Scegli una nuova password</a></p>"
                    + "<p>Il link è personale e vale per un solo utilizzo entro 20 minuti. "
                    + "Se non hai richiesto il link o non riconosci l’invito, ignora questo messaggio. "
                    + "La password rimane invariata finché non ne scegli una nuova.";
        }
        return "<!doctype html><html lang='it'><body><h2>" + HtmlUtils.htmlEscape(subject)
                + "</h2><p>" + body + "</p><p>Activity Manager · Colors Dev</p></body></html>";
    }
}
