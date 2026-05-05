package com.colorreplace.service;

import com.colorreplace.entity.BatchTask;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class BatchTaskManager {

    private final Map<String, BatchTask> tasks = new ConcurrentHashMap<>();

    public BatchTask createTask(int totalImages) {
        BatchTask task = new BatchTask(totalImages);
        tasks.put(task.getTaskId(), task);
        return task;
    }

    public BatchTask getTask(String taskId) {
        return tasks.get(taskId);
    }

    public void updateTaskProgress(String taskId, boolean success, String imageName) {
        BatchTask task = tasks.get(taskId);
        if (task != null) {
            task.incrementProcessed(success, imageName);
        }
    }

    public void setTaskProcessing(String taskId) {
        BatchTask task = tasks.get(taskId);
        if (task != null) {
            task.setProcessing();
        }
    }

    public void setTaskFailed(String taskId, String errorMessage) {
        BatchTask task = tasks.get(taskId);
        if (task != null) {
            task.setFailed(errorMessage);
        }
    }

    public void removeTask(String taskId) {
        tasks.remove(taskId);
    }
}
