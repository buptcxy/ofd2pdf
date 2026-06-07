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

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class OfdConvertController {

    private static final Logger log = LoggerFactory.getLogger(OfdConvertController.class);

    @PostMapping("/convert")
    public ResponseEntity<?> convertOfdToPdf(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ResponseEntity.badRequest().body("请选择OFD文件");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !originalFilename.toLowerCase().endsWith(".ofd")) {
            return ResponseEntity.badRequest().body("仅支持OFD格式文件");
        }

        Path tempOfd = null;
        Path tempPdf = null;
        try {
            // 将上传的OFD文件保存到临时文件
            tempOfd = Files.createTempFile("ofd_", ".ofd");
            file.transferTo(tempOfd.toFile());

            // 创建临时PDF输出文件
            tempPdf = Files.createTempFile("pdf_", ".pdf");

            // 执行OFD转PDF
            ConvertHelper.toPdf(tempOfd, tempPdf);

            // 读取PDF文件内容
            byte[] pdfBytes = Files.readAllBytes(tempPdf);

            // 生成PDF文件名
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
            // 清理临时文件
            try { if (tempOfd != null) Files.deleteIfExists(tempOfd); } catch (Exception ignored) {}
            try { if (tempPdf != null) Files.deleteIfExists(tempPdf); } catch (Exception ignored) {}
        }
    }
}
