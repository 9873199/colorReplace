package com.colorreplace.service;

import com.colorreplace.util.ColorUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class ImageProcessorService {

    @Value("${color-replace.algorithm:CIEDE2000}")
    private String defaultAlgorithm;

    public BufferedImage processImage(BufferedImage originalImage, Color sourceColor, Color targetColor, 
                                        double tolerance, String algorithm) {
        if (algorithm == null || algorithm.isEmpty()) {
            algorithm = defaultAlgorithm;
        }

        int width = originalImage.getWidth();
        int height = originalImage.getHeight();
        int type = originalImage.getType();
        
        BufferedImage resultImage = new BufferedImage(width, height, type);
        
        double threshold = ColorUtil.toleranceToThreshold(tolerance, algorithm);
        
        boolean hasAlpha = type == BufferedImage.TYPE_INT_ARGB || type == BufferedImage.TYPE_4BYTE_ABGR;
        
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = originalImage.getRGB(x, y);
                Color pixelColor = new Color(rgb, hasAlpha);
                
                if (pixelColor.getAlpha() == 0) {
                    resultImage.setRGB(x, y, rgb);
                    continue;
                }
                
                Color rgbPixel = new Color(pixelColor.getRed(), pixelColor.getGreen(), pixelColor.getBlue());
                double delta = ColorUtil.calculateDeltaE(rgbPixel, sourceColor, algorithm);
                
                if (delta <= threshold) {
                    if (hasAlpha) {
                        Color newColor = new Color(targetColor.getRed(), targetColor.getGreen(), 
                                                    targetColor.getBlue(), pixelColor.getAlpha());
                        resultImage.setRGB(x, y, newColor.getRGB());
                    } else {
                        resultImage.setRGB(x, y, targetColor.getRGB());
                    }
                } else {
                    resultImage.setRGB(x, y, rgb);
                }
            }
        }
        
        return resultImage;
    }

    public BufferedImage processImageParallel(BufferedImage originalImage, Color sourceColor, Color targetColor,
                                                double tolerance, String algorithm) {
        final String finalAlgorithm = (algorithm == null || algorithm.isEmpty()) ? defaultAlgorithm : algorithm;

        int width = originalImage.getWidth();
        int height = originalImage.getHeight();
        int type = originalImage.getType();
        
        BufferedImage resultImage = new BufferedImage(width, height, type);
        
        final double finalThreshold = ColorUtil.toleranceToThreshold(tolerance, finalAlgorithm);
        final boolean finalHasAlpha = type == BufferedImage.TYPE_INT_ARGB || type == BufferedImage.TYPE_4BYTE_ABGR;
        final Color finalSourceColor = sourceColor;
        final Color finalTargetColor = targetColor;
        final int finalWidth = width;
        
        int numCores = Runtime.getRuntime().availableProcessors();
        int chunkSize = Math.max(height / (numCores * 2), 100);
        
        ExecutorService executor = Executors.newFixedThreadPool(numCores);
        AtomicInteger progress = new AtomicInteger(0);
        
        for (int startY = 0; startY < height; startY += chunkSize) {
            final int currentStartY = startY;
            final int currentEndY = Math.min(startY + chunkSize, height);
            
            executor.submit(() -> {
                for (int y = currentStartY; y < currentEndY; y++) {
                    for (int x = 0; x < finalWidth; x++) {
                        int rgb = originalImage.getRGB(x, y);
                        Color pixelColor = new Color(rgb, finalHasAlpha);
                        
                        if (pixelColor.getAlpha() == 0) {
                            resultImage.setRGB(x, y, rgb);
                            continue;
                        }
                        
                        Color rgbPixel = new Color(pixelColor.getRed(), pixelColor.getGreen(), pixelColor.getBlue());
                        double delta = ColorUtil.calculateDeltaE(rgbPixel, finalSourceColor, finalAlgorithm);
                        
                        if (delta <= finalThreshold) {
                            if (finalHasAlpha) {
                                Color newColor = new Color(finalTargetColor.getRed(), finalTargetColor.getGreen(),
                                                            finalTargetColor.getBlue(), pixelColor.getAlpha());
                                resultImage.setRGB(x, y, newColor.getRGB());
                            } else {
                                resultImage.setRGB(x, y, finalTargetColor.getRGB());
                            }
                        } else {
                            resultImage.setRGB(x, y, rgb);
                        }
                    }
                }
                progress.addAndGet(currentEndY - currentStartY);
            });
        }
        
        executor.shutdown();
        try {
            executor.awaitTermination(5, TimeUnit.MINUTES);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Image processing interrupted", e);
        }
        
        return resultImage;
    }
}
