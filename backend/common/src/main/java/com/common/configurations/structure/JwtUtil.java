package com.common.configurations.structure;

import java.time.Instant;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.common.security.EmailNormalization;

@Component
public class JwtUtil {

    @Autowired
    PropertiesKey propertiesKey;

    public String generateToken(String userEmail) {
        String subject = EmailNormalization.normalize(userEmail);
        if (subject == null || subject.isEmpty()) {
            throw new IllegalArgumentException("Email utente obbligatoria per il token.");
        }
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(subject)
                .issuedAt(now)
                .expiresAt(now.plusSeconds(3600))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(propertiesKey.getSecretKey()));
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
