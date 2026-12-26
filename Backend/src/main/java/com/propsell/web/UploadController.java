package com.propsell.web;

import com.propsell.domain.error.ValidationException;
import com.propsell.domain.port.FileStorage;
import com.propsell.web.dto.Dtos.UploadResponse;
import java.io.IOException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Property photo upload. Returns the URL to put in the property's "image" field. */
@RestController
@RequestMapping("/api/uploads")
public class UploadController {

    private final FileStorage storage;

    public UploadController(FileStorage storage) {
        this.storage = storage;
    }

    @PostMapping
    public UploadResponse upload(@RequestParam("file") MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new ValidationException("image", "Choose an image file.");
        }
        String type = file.getContentType();
        if (type == null || !(type.equals("image/jpeg") || type.equals("image/png") || type.equals("image/webp"))) {
            throw new ValidationException("image", "Please choose an image file (JPG, PNG or WebP).");
        }
        return new UploadResponse(storage.store(file.getOriginalFilename(), type, file.getBytes()));
    }
}
