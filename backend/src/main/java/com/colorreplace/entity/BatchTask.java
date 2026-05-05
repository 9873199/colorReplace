package com.colorreplace.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class BatchTask {

    private String taskId;
    private TaskStatus status;
    private int totalImages;
    private int processedImages;
    private int successCount;
    private int failedCount;
    private String errorMessage;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private List<String> processedImageIds;
    private List<String> failedImageNames;

    public BatchTask() {
        this.taskId = UUID.randomUUID().toString();
        this.status = TaskStatus.PENDING;
        this.totalImages = 0;
        this.processedImages = 0;
        this.successCount = 0;
        this.failedCount = 0;
        this.processedImageIds = new ArrayList<>();
        this.failedImageNames = new ArrayList<>();
        this.startTime = LocalDateTime.now();
    }

    public BatchTask(int totalImages) {
        this();
        this.totalImages = totalImages;
    }

    public void incrementProcessed(boolean success, String imageName) {
        this.processedImages++;
        if (success) {
            this.successCount++;
        } else {
            this.failedCount++;
            if (imageName != null) {
                this.failedImageNames.add(imageName);
            }
        }
        
        if (this.processedImages >= this.totalImages) {
            this.status = TaskStatus.COMPLETED;
            this.endTime = LocalDateTime.now();
        } else {
            this.status = TaskStatus.PROCESSING;
        }
    }

    public void setProcessing() {
        this.status = TaskStatus.PROCESSING;
    }

    public void setFailed(String errorMessage) {
        this.status = TaskStatus.FAILED;
        this.errorMessage = errorMessage;
        this.endTime = LocalDateTime.now();
    }

    public double getProgress() {
        if (totalImages == 0) return 0;
        return (double) processedImages / totalImages * 100;
    }

    public String getTaskId() {
        return taskId;
    }

    public void setTaskId(String taskId) {
        this.taskId = taskId;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public void setStatus(TaskStatus status) {
        this.status = status;
    }

    public int getTotalImages() {
        return totalImages;
    }

    public void setTotalImages(int totalImages) {
        this.totalImages = totalImages;
    }

    public int getProcessedImages() {
        return processedImages;
    }

    public void setProcessedImages(int processedImages) {
        this.processedImages = processedImages;
    }

    public int getSuccessCount() {
        return successCount;
    }

    public void setSuccessCount(int successCount) {
        this.successCount = successCount;
    }

    public int getFailedCount() {
        return failedCount;
    }

    public void setFailedCount(int failedCount) {
        this.failedCount = failedCount;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public List<String> getProcessedImageIds() {
        return processedImageIds;
    }

    public void setProcessedImageIds(List<String> processedImageIds) {
        this.processedImageIds = processedImageIds;
    }

    public List<String> getFailedImageNames() {
        return failedImageNames;
    }

    public void setFailedImageNames(List<String> failedImageNames) {
        this.failedImageNames = failedImageNames;
    }

    public enum TaskStatus {
        PENDING,
        PROCESSING,
        COMPLETED,
        FAILED
    }
}
