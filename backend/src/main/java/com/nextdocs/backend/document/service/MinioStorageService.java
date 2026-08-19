package com.nextdocs.backend.document.service;

import io.minio.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;

@Slf4j
@Service
@RequiredArgsConstructor
public class MinioStorageService implements StorageService {

    private final MinioClient minioClient;

    @Override
    public String uploadFile(MultipartFile file, String objectName) {
        try {
            String bucketName = "nextdocs-bucket";

            // Vérifier si le bucket existe, sinon le créer
            boolean found = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
            if (!found) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
                log.info("Bucket '{}' créé avec succès.", bucketName);
            }

            // Upload du fichier
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(objectName)
                            .stream(file.getInputStream(), file.getSize(), -1)
                            .contentType(file.getContentType())
                            .build()
            );

            log.info("Fichier '{}' uploadé avec succès vers MinIO.", objectName);
            return objectName;
        } catch (Exception e) {
            log.error("Erreur lors de l'upload vers MinIO : {}", e.getMessage());
            throw new RuntimeException("Erreur lors de l'upload du fichier", e);
        }
    }

    @Override
    public InputStream downloadFile(String objectName) {
        try {
            log.info("Téléchargement du fichier '{}' depuis MinIO.", objectName);
            return minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket("nextdocs-bucket")
                            .object(objectName)
                            .build()
            );
        } catch (Exception e) {
            log.error("Erreur lors du téléchargement de MinIO : {}", e.getMessage());
            throw new RuntimeException("Erreur lors du téléchargement du fichier", e);
        }
    }

    @Override
    public void deleteFile(String objectName) {
        try {
            log.info("Suppression du fichier '{}' dans MinIO.", objectName);
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket("nextdocs-bucket")
                            .object(objectName)
                            .build()
            );
        } catch (Exception e) {
            log.error("Erreur lors de la suppression dans MinIO : {}", e.getMessage());
            // On ne lance pas d'exception ici car on ne veut pas bloquer la suppression en base si MinIO échoue.
        }
    }
}