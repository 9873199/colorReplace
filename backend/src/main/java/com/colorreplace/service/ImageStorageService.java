package com.colorreplace.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
public class ImageStorageService {

    @Value("${color-replace.max-file-size:20971520}")
    private long maxFileSize;

    private final String uploadDir = "uploads";
    private final String processedDir = "processed";
    private final Map<String, ImageInfo> imageRegistry = new HashMap<>();

    public static class ImageInfo {
        private String id;
        private String originalName;
        private String uploadPath;
        private String processedPath;
        private String format;
        private long size;
        private LocalDateTime uploadTime;
        private boolean processed;

        public ImageInfo(String id, String originalName, String uploadPath, String format, long size) {
            this.id = id;
            this.originalName = originalName;
            this.uploadPath = uploadPath;
            this.format = format;
            this.size = size;
            this.uploadTime = LocalDateTime.now();
            this.processed = false;
        }

        public String getId() { return id; }
        public String getOriginalName() { return originalName; }
        public String getUploadPath() { return uploadPath; }
        public String getProcessedPath() { return processedPath; }
        public void setProcessedPath(String processedPath) { this.processedPath = processedPath; }
        public String getFormat() { return format; }
        public long getSize() { return size; }
        public LocalDateTime getUploadTime() { return uploadTime; }
        public boolean isProcessed() { return processed; }
        public void setProcessed(boolean processed) { this.processed = processed; }
    }

    public ImageStorageService() {
        try {
            Files.createDirectories(Paths.get(uploadDir));
            Files.createDirectories(Paths.get(processedDir));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public ImageInfo storeImage(MultipartFile file) throws IOException {
        if (file.getSize() > maxFileSize) {
            throw new IOException("File size exceeds maximum limit of " + (maxFileSize / 1024 / 1024) + "MB");
        }

        String originalFilename = file.getOriginalFilename();
        String format = getFileExtension(originalFilename);
        String id = UUID.randomUUID().toString();
        
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String filename = id + "_" + timestamp + "." + format;
        Path uploadPath = Paths.get(uploadDir, filename);
        
        Files.copy(file.getInputStream(), uploadPath);
        
        ImageInfo info = new ImageInfo(id, originalFilename, uploadPath.toString(), format, file.getSize());
        imageRegistry.put(id, info);
        
        return info;
    }

    public BufferedImage getOriginalImage(String id) throws IOException {
        ImageInfo info = imageRegistry.get(id);
        if (info == null) {
            throw new IOException("Image not found: " + id);
        }
        return ImageIO.read(new File(info.getUploadPath()));
    }

    public void saveProcessedImage(String id, BufferedImage image) throws IOException {
        ImageInfo info = imageRegistry.get(id);
        if (info == null) {
            throw new IOException("Image not found: " + id);
        }

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String filename = id + "_processed_" + timestamp + "." + info.getFormat();
        Path processedPath = Paths.get(processedDir, filename);
        
        ImageIO.write(image, info.getFormat().toUpperCase(), processedPath.toFile());
        
        info.setProcessedPath(processedPath.toString());
        info.setProcessed(true);
    }

    public File getProcessedImageFile(String id) throws IOException {
        ImageInfo info = imageRegistry.get(id);
        if (info == null || !info.isProcessed()) {
            throw new IOException("Processed image not found: " + id);
        }
        return new File(info.getProcessedPath());
    }

    public byte[] createZipFile(String[] imageIds) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            for (String id : imageIds) {
                ImageInfo info = imageRegistry.get(id);
                if (info != null && info.isProcessed()) {
                    File file = new File(info.getProcessedPath());
                    if (file.exists()) {
                        String entryName = info.getOriginalName().replaceAll("\\.[^.]+$", "") 
                                         + "_processed." + info.getFormat();
                        ZipEntry entry = new ZipEntry(entryName);
                        zos.putNextEntry(entry);
                        
                        Files.copy(file.toPath(), zos);
                        zos.closeEntry();
                    }
                }
            }
        }
        return baos.toByteArray();
    }

    public ImageInfo getImageInfo(String id) {
        return imageRegistry.get(id);
    }

    public void removeImage(String id) {
        ImageInfo info = imageRegistry.remove(id);
        if (info != null) {
            try {
                if (info.getUploadPath() != null) {
                    Files.deleteIfExists(Paths.get(info.getUploadPath()));
                }
                if (info.getProcessedPath() != null) {
                    Files.deleteIfExists(Paths.get(info.getProcessedPath()));
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    private String getFileExtension(String filename) {
        if (filename == null) return "png";
        int lastDot = filename.lastIndexOf('.');
        if (lastDot > 0 && lastDot < filename.length() - 1) {
            return filename.substring(lastDot + 1).toLowerCase();
        }
        return "png";
    }
}
