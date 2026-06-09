package com.ofd2pdf.controller;

import org.ofdrw.converter.ConvertHelper;
import org.ofdrw.converter.GeneralConvertException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicLong;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class OfdConvertController {

    private static final Logger log = LoggerFactory.getLogger(OfdConvertController.class);

    private static final long MAX_FILE_SIZE = 50 * 1024 * 1024; // 50MB

    // 简易限流：每分钟最多60次请求
    private final AtomicLong requestCount = new AtomicLong(0);
    private volatile long lastResetTime = System.currentTimeMillis();
    private static final long RATE_LIMIT = 60;
    private static final long RATE_WINDOW_MS = 60_000;

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("OK");
    }

    @PostMapping("/convert")
    public ResponseEntity<?> convertOfdToPdf(@RequestParam("file") MultipartFile file) {
        // 限流检查
        if (!checkRateLimit()) {
            return ResponseEntity.status(429).body("请求过于频繁，请稍后再试");
        }

        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("请选择OFD文件");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            return ResponseEntity.badRequest().body("文件大小不能超过50MB");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !originalFilename.toLowerCase().endsWith(".ofd")) {
            return ResponseEntity.badRequest().body("仅支持OFD格式文件");
        }

        Path tempOfd = null;
        Path tempPdf = null;
        try {
            tempOfd = Files.createTempFile("ofd_", ".ofd");
            file.transferTo(tempOfd.toFile());

            tempPdf = Files.createTempFile("pdf_", ".pdf");

            ConvertHelper.toPdf(tempOfd, tempPdf);

            byte[] pdfBytes = Files.readAllBytes(tempPdf);

            String pdfFilename = originalFilename.substring(0, originalFilename.lastIndexOf('.')) + ".pdf";

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" +
                            new String(pdfFilename.getBytes("UTF-8"), "ISO-8859-1") + "\"")
                    .contentType(MediaType.APPLICATION_PDF)
                    .contentLength(pdfBytes.length)
                    .body(pdfBytes);

        } catch (GeneralConvertException e) {
            log.error("OFD转PDF转换失败", e);
            return ResponseEntity.internalServerError().body("OFD转换失败: " + e.getMessage());
        } catch (Exception e) {
            log.error("处理文件时出错", e);
            return ResponseEntity.internalServerError().body("处理失败: " + e.getMessage());
        } finally {
            try { if (tempOfd != null) Files.deleteIfExists(tempOfd); } catch (Exception ignored) {}
            try { if (tempPdf != null) Files.deleteIfExists(tempPdf); } catch (Exception ignored) {}
        }
    }

    private boolean checkRateLimit() {
        long now = System.currentTimeMillis();
        if (now - lastResetTime > RATE_WINDOW_MS) {
            lastResetTime = now;
            requestCount.set(0);
        }
        return requestCount.incrementAndGet() <= RATE_LIMIT;
    }
}
