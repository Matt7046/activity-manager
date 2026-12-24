package com.common.dto.user;

import java.util.List;
import com.common.dto.structure.InterfaceDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data // Genera getter, setter, toString, equals e hashCode
@NoArgsConstructor // Genera un costruttore senza argomenti
@AllArgsConstructor // Genera un costruttore con tutti i campi
public class UserPointDTO implements InterfaceDTO {

    private String _id; // Identificatore unico
    private String email;
    private String emailChild;
    @lombok.ToString.Exclude
    private String password;
    private Integer points;
    private List<PointDTO> pointFigli;
    private List<String> emailFigli;
    /**
     * Se true (default in API), l'elenco {@code emailFigli} restituito contiene solo figli con conferma.
     * Se false, tutti i figli collegati.
     */
    private Boolean onlyCheckedChildren;
    /** Richiesta: genitori (email in chiaro) da confermare per il figlio loggato. */
    private List<String> confirmParentEmails;
    private Integer type;
    private String numeroPunti;
    private Integer usePoints;
    private String nameImage;
    /** _id della card: aggiorna solo quell'immagine (chiave in imagesBySlot). */
    private String imageCardId;
    private Boolean operation;
    private String emailUserCurrent;
    private Integer page;
    private Integer size;
    private String field;
    private Boolean unpaged;
    private Integer status;
}
