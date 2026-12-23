package com.mancave.barberhub.barbers.presentationlayer;

import com.mancave.barberhub.barbers.businesslayer.BarberPhotoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/barbers/{id}/photo")
@RequiredArgsConstructor
public class BarberPhotoController {
    private final BarberPhotoService photos;

    @PutMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BarberResponseDTO upload(@PathVariable UUID id, @RequestPart("file") MultipartFile file) {
        return photos.upload(id, file);
    }

    @DeleteMapping
    public BarberResponseDTO remove(@PathVariable UUID id) {
        return photos.remove(id);
    }
}
