package com.imageService.processor;

import com.imageService.dto.UploadResultDTO;
import com.common.dto.structure.ResponseDTO;
import com.common.structure.status.ActivityHttpStatus;
import com.imageService.dto.ImageDTO;
import com.common.structure.exception.BadRequestException;
import com.common.structure.messages.ImageMessages;
import com.common.user.UserPointImageSlots;
import com.imageService.service.ImageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import java.io.IOException;
import java.util.ArrayList;

@Component
public class ImageProcessor {

    @Autowired
    ImageService imageService;
    @Autowired
    ImageMessages imageMessages;
    @Autowired
    UserPointImageSlots userPointImageSlots;

    @Autowired
    com.common.security.ResourceAccessClient access;

    public Mono<ResponseDTO> uploadImage(ImageDTO image) {
        if (image.getEmail() == null || image.getEmail().isBlank()) {
            return Mono.error(new BadRequestException(imageMessages.uploadEmailMissing()));
        }
        return access.assertCanAccess(image.getEmail())
                .then(Mono.fromCallable(() -> userPointImageSlots.buildPublicId(
                        image.getEmail(), image.getImageCardId()))
                        .subscribeOn(reactor.core.scheduler.Schedulers.boundedElastic()))
                .flatMap(publicId -> uploadAuthorized(image, publicId));
    }

    private Mono<ResponseDTO> uploadAuthorized(ImageDTO image, String publicId) {
        image.setNameImage(publicId);
        return DataBufferUtils.join(image.getFile().content())
                .map(dataBuffer -> {
                    try {
                        byte[] bytes = new byte[dataBuffer.readableByteCount()];
                        dataBuffer.read(bytes);
                        return bytes;
                    } finally {
                        DataBufferUtils.release(dataBuffer);
                    }
                })
                .publishOn(reactor.core.scheduler.Schedulers.boundedElastic())
                .flatMap(bytes -> {
                    try {
                        UploadResultDTO result = imageService.uploadImage(image, bytes);
                        return Mono.just(new ResponseDTO(result, ActivityHttpStatus.OK.value(), new ArrayList<>()));
                    } catch (IOException e) {
                        return Mono.error(e);
                    }
                });
    }
}
