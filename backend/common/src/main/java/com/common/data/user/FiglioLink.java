package com.common.data.user;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Collegamento genitore–figlio: email cifrata (come in {@code emailFigli}) e conferma lato figlio per quel genitore. */
@Data
@NoArgsConstructor
public class FiglioLink {
    private String email;
    private Boolean check;
    private Date pendingUntil;

    public FiglioLink(String email, Boolean check) {
        this.email = email;
        this.check = check;
        if (Boolean.FALSE.equals(check)) {
            pendingUntil = Date.from(Instant.now().plus(30, ChronoUnit.DAYS));
        }
    }

    public boolean expiredAt(Instant now) {
        return Boolean.FALSE.equals(check) && pendingUntil != null && !pendingUntil.toInstant().isAfter(now);
    }
}
