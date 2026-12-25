package com.common.data.user;

import com.common.dto.auth.Point;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;
import java.util.Map;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "userpoint") // Specifica la collezione nel database
@Data // Genera getter, setter, toString, equals e hashCode
@NoArgsConstructor // Genera un costruttore senza argomenti
@AllArgsConstructor // Genera un costruttore con tutti i campi
public class UserPoint {
    @Id
    private String _id;
    private String email;
    @lombok.ToString.Exclude
    @com.fasterxml.jackson.annotation.JsonIgnore
    private String password;
    private Integer type;
    private List<String> emailFigli;
    /** Stato conferma per ogni figlio (email cifrata); un figlio può avere più genitori con {@code check} distinti. */
    private List<FiglioLink> figliLinks;
    private Integer points;
    /** Path immagine per id card (chiave = card id dal frontend). */
    private Map<String, String> imagesBySlot;
    @com.fasterxml.jackson.annotation.JsonIgnore
    @lombok.ToString.Exclude
    private String imageNamespace;
    private Integer status;
    /** Solo input in registrazione: non persistito su Mongo. */
    @Transient
    private List<Point> pointFigli;
    @Transient
    private String emailChild;
    @Transient
    private String emailUserCurrent;
    @Transient
    private String nameImage;
    /** _id card (frontend): una sola immagine aggiornata per richiesta. */
    @Transient
    private String imageCardId;
    @Transient
    private Boolean operation;
    @Transient
    private Integer usePoints;
}
