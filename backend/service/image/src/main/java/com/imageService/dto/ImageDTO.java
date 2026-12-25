package com.imageService.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.http.codec.multipart.FilePart;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ImageDTO {
    String nameImage;
    FilePart file;
    Integer width;
    Integer height;
    /** Slot card (0, 1, 2) obbligatorio. */
    String imageCardId;
    /** Profilo cui appartiene lo slot. */
    String email;
}
