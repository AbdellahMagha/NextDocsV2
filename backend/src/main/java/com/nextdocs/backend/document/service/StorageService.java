package com.nextdocs.backend.document.service;

import org.springframework.web.multipart.MultipartFile;
import java.io.InputStream;

public interface StorageService {
    String uploadFile(MultipartFile file, String objectName);
    InputStream downloadFile(String objectName);
    void deleteFile(String objectName);
}