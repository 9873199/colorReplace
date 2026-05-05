package com.colorreplace.controller;

import com.colorreplace.entity.BatchTask;
import com.colorreplace.service.*;
import com.colorreplace.util.ColorUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.scheduling.annotation.Async;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

@RestController
@RequestMapping("/api/images")
public class ImageController {

    @Autowired
    private ImageProcessorService imageProcessorService;

    @Autowired
    private ImageStorageService imageStorageService;

    @Autowired
    private BatchTaskManager batchTaskManager;

    @Autowired
    private HistoryService historyService;

    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> uploadImage(@RequestParam("file") MultipartFile file) {
        Map<String, Object> response = new HashMap<>();
        try {
            ImageStorageService.ImageInfo info = imageStorageService.storeImage(file);
            response.put("success", true);
            response.put("id", info.getId());
            response.put("name", info.getOriginalName());
            response.put("size", info.getSize());
            response.put("format", info.getFormat());
            return ResponseEntity.ok(response);
        } catch (IOException e) {
            response.put("success", false);
            response.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/upload/batch")
    public ResponseEntity<Map<String, Object>> uploadBatchImages(@RequestParam("files") MultipartFile[] files) {
        Map<String, Object> response = new HashMap<>();
        List<Map<String, Object>> uploadedImages = new ArrayList<>();
        int failedCount = 0;

        for (MultipartFile file : files) {
            try {
                ImageStorageService.ImageInfo info = imageStorageService.storeImage(file);
                Map<String, Object> imageInfo = new HashMap<>();
                imageInfo.put("id", info.getId());
                imageInfo.put("name", info.getOriginalName());
                imageInfo.put("size", info.getSize());
                imageInfo.put("format", info.getFormat());
                uploadedImages.add(imageInfo);
            } catch (IOException e) {
                failedCount++;
            }
        }

        response.put("success", true);
        response.put("uploaded", uploadedImages);
        response.put("failedCount", failedCount);
        response.put("total", files.length);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/process")
    public ResponseEntity<Map<String, Object>> processImage(
            @RequestParam("imageId") String imageId,
            @RequestParam("srcColor") String srcColor,
            @RequestParam("dstColor") String dstColor,
            @RequestParam("tolerance") Double tolerance,
            @RequestParam(value = "algorithm", defaultValue = "CIEDE2000") String algorithm) {
        
        Map<String, Object> response = new HashMap<>();
        try {
            BufferedImage originalImage = imageStorageService.getOriginalImage(imageId);
            Color sourceColor = ColorUtil.hexToColor(srcColor);
            Color targetColor = ColorUtil.hexToColor(dstColor);

            BufferedImage processedImage;
            int pixelCount = originalImage.getWidth() * originalImage.getHeight();
            
            if (pixelCount > 1000000) {
                processedImage = imageProcessorService.processImageParallel(
                    originalImage, sourceColor, targetColor, tolerance, algorithm);
            } else {
                processedImage = imageProcessorService.processImage(
                    originalImage, sourceColor, targetColor, tolerance, algorithm);
            }

            imageStorageService.saveProcessedImage(imageId, processedImage);
            
            historyService.saveHistory(srcColor, dstColor, tolerance, algorithm);

            response.put("success", true);
            response.put("imageId", imageId);
            response.put("width", processedImage.getWidth());
            response.put("height", processedImage.getHeight());
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/process/batch")
    public ResponseEntity<Map<String, Object>> processBatchImages(
            @RequestBody BatchProcessRequest request) {
        
        Map<String, Object> response = new HashMap<>();
        
        if (request.getImageIds() == null || request.getImageIds().length == 0) {
            response.put("success", false);
            response.put("error", "No images selected");
            return ResponseEntity.badRequest().body(response);
        }

        BatchTask task = batchTaskManager.createTask(request.getImageIds().length);
        response.put("success", true);
        response.put("taskId", task.getTaskId());
        response.put("totalImages", task.getTotalImages());

        processBatchAsync(task.getTaskId(), request.getImageIds(), request.getSrcColor(), 
                          request.getDstColor(), request.getTolerance(), request.getAlgorithm());

        return ResponseEntity.ok(response);
    }

    @Async("imageProcessExecutor")
    public void processBatchAsync(String taskId, String[] imageIds, String srcColor, 
                                   String dstColor, double tolerance, String algorithm) {
        batchTaskManager.setTaskProcessing(taskId);
        
        Color sourceColor = ColorUtil.hexToColor(srcColor);
        Color targetColor = ColorUtil.hexToColor(dstColor);

        for (String imageId : imageIds) {
            try {
                BufferedImage originalImage = imageStorageService.getOriginalImage(imageId);
                ImageStorageService.ImageInfo info = imageStorageService.getImageInfo(imageId);
                
                int pixelCount = originalImage.getWidth() * originalImage.getHeight();
                BufferedImage processedImage;
                
                if (pixelCount > 1000000) {
                    processedImage = imageProcessorService.processImageParallel(
                        originalImage, sourceColor, targetColor, tolerance, algorithm);
                } else {
                    processedImage = imageProcessorService.processImage(
                        originalImage, sourceColor, targetColor, tolerance, algorithm);
                }

                imageStorageService.saveProcessedImage(imageId, processedImage);
                batchTaskManager.updateTaskProgress(taskId, true, info != null ? info.getOriginalName() : imageId);
            } catch (Exception e) {
                ImageStorageService.ImageInfo info = imageStorageService.getImageInfo(imageId);
                batchTaskManager.updateTaskProgress(taskId, false, info != null ? info.getOriginalName() : imageId);
            }
        }

        historyService.saveHistory(srcColor, dstColor, tolerance, algorithm);
    }

    @GetMapping("/task/{taskId}")
    public ResponseEntity<Map<String, Object>> getTaskStatus(@PathVariable String taskId) {
        Map<String, Object> response = new HashMap<>();
        BatchTask task = batchTaskManager.getTask(taskId);
        
        if (task == null) {
            response.put("success", false);
            response.put("error", "Task not found");
            return ResponseEntity.badRequest().body(response);
        }

        response.put("success", true);
        response.put("taskId", task.getTaskId());
        response.put("status", task.getStatus().toString());
        response.put("progress", task.getProgress());
        response.put("totalImages", task.getTotalImages());
        response.put("processedImages", task.getProcessedImages());
        response.put("successCount", task.getSuccessCount());
        response.put("failedCount", task.getFailedCount());
        
        if (task.getFailedCount() > 0) {
            response.put("failedImages", task.getFailedImageNames());
        }

        return ResponseEntity.ok(response);
    }

    @GetMapping("/preview/{imageId}")
    public ResponseEntity<Resource> getProcessedImage(@PathVariable String imageId) {
        try {
            File file = imageStorageService.getProcessedImageFile(imageId);
            ImageStorageService.ImageInfo info = imageStorageService.getImageInfo(imageId);
            
            Resource resource = new FileSystemResource(file);
            
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
            String filename = info.getOriginalName().replaceAll("\\.[^.]+$", "") + "_processed_" + timestamp + "." + info.getFormat();
            
            return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("image/" + info.getFormat()))
                .body(resource);
        } catch (IOException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/original/{imageId}")
    public ResponseEntity<Resource> getOriginalImage(@PathVariable String imageId) {
        try {
            ImageStorageService.ImageInfo info = imageStorageService.getImageInfo(imageId);
            if (info == null) {
                return ResponseEntity.notFound().build();
            }
            
            File file = new File(info.getUploadPath());
            Resource resource = new FileSystemResource(file);
            
            return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + info.getOriginalName() + "\"")
                .contentType(MediaType.parseMediaType("image/" + info.getFormat()))
                .body(resource);
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping("/download/batch")
    public ResponseEntity<Resource> downloadBatch(@RequestBody DownloadBatchRequest request) {
        try {
            byte[] zipData = imageStorageService.createZipFile(request.getImageIds());
            
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
            String filename = "processed_images_" + timestamp + ".zip";
            
            ByteArrayResource resource = new ByteArrayResource(zipData);
            
            return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("application/zip"))
                .contentLength(zipData.length)
                .body(resource);
        } catch (IOException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    @DeleteMapping("/{imageId}")
    public ResponseEntity<Map<String, Object>> deleteImage(@PathVariable String imageId) {
        Map<String, Object> response = new HashMap<>();
        try {
            imageStorageService.removeImage(imageId);
            response.put("success", true);
            response.put("message", "Image removed: " + imageId);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    public static class BatchProcessRequest {
        private String[] imageIds;
        private String srcColor;
        private String dstColor;
        private double tolerance;
        private String algorithm;

        public String[] getImageIds() { return imageIds; }
        public void setImageIds(String[] imageIds) { this.imageIds = imageIds; }
        public String getSrcColor() { return srcColor; }
        public void setSrcColor(String srcColor) { this.srcColor = srcColor; }
        public String getDstColor() { return dstColor; }
        public void setDstColor(String dstColor) { this.dstColor = dstColor; }
        public double getTolerance() { return tolerance; }
        public void setTolerance(double tolerance) { this.tolerance = tolerance; }
        public String getAlgorithm() { return algorithm; }
        public void setAlgorithm(String algorithm) { this.algorithm = algorithm; }
    }

    public static class DownloadBatchRequest {
        private String[] imageIds;

        public String[] getImageIds() { return imageIds; }
        public void setImageIds(String[] imageIds) { this.imageIds = imageIds; }
    }
}
