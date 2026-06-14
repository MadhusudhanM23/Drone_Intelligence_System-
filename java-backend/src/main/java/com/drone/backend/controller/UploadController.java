package com.drone.backend.controller;

import com.drone.backend.model.Dto.UploadResponse;
import com.drone.backend.model.Dto.UploadStatusResponse;
import com.drone.backend.service.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.*;

@RestController
@RequestMapping("/api/upload")
public class UploadController {

    private static final String UPLOAD_DIR_PATH = "data/uploaded_documents";
    private final ChatService chatService;

    @Autowired
    public UploadController(ChatService chatService) {
        this.chatService = chatService;
        File uploadDir = new File(UPLOAD_DIR_PATH);
        if (!uploadDir.exists()) {
            uploadDir.mkdirs();
        }
    }

    @PostMapping("/document")
    public ResponseEntity<UploadResponse> uploadDocument(@RequestParam("file") MultipartFile file) {
        try {
            String originalFilename = file.getOriginalFilename();
            if (originalFilename == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(UploadResponse.builder().success(false).message("Filename missing").build());
            }

            String ext = "";
            int dotIdx = originalFilename.lastIndexOf('.');
            if (dotIdx >= 0) {
                ext = originalFilename.substring(dotIdx).toLowerCase();
            }

            List<String> allowedExtensions = Arrays.asList(".pdf", ".txt", ".md", ".csv");
            if (!allowedExtensions.contains(ext)) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(UploadResponse.builder()
                                .success(false)
                                .message("File type " + ext + " not supported. Allowed: " + String.join(", ", allowedExtensions))
                                .build());
            }

            String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
            String safeFilename = timestamp + "_" + originalFilename;
            Path filePath = Paths.get(UPLOAD_DIR_PATH, safeFilename);

            // Save the file
            Files.write(filePath, file.getBytes());

            // Get content for indexing (safely decoding as string)
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);

            // Call RAG Service to index the document
            Map<String, Object> indexingResult = chatService.forwardDocument(content, safeFilename, originalFilename, timestamp);

            boolean success = indexingResult != null && Boolean.TRUE.equals(indexingResult.get("success"));
            int count = success ? (Integer) indexingResult.getOrDefault("count", 0) : 0;
            String errorMsg = success ? null : (indexingResult != null ? (String) indexingResult.get("error") : "Indexing failed");

            return ResponseEntity.ok(UploadResponse.builder()
                    .success(success)
                    .message(success ? "Document '" + originalFilename + "' successfully uploaded and indexed" : "Document saved but indexing failed")
                    .filename(safeFilename)
                    .document_count(count)
                    .error(errorMsg)
                    .build());

        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(UploadResponse.builder().success(false).message("Upload failed").error(e.getMessage()).build());
        }
    }

    @PostMapping("/documents/batch")
    public List<UploadResponse> uploadDocumentsBatch(@RequestParam("files") MultipartFile[] files) {
        List<UploadResponse> responses = new ArrayList<>();
        for (MultipartFile file : files) {
            try {
                ResponseEntity<UploadResponse> response = uploadDocument(file);
                responses.add(response.getBody());
            } catch (Exception e) {
                responses.add(UploadResponse.builder()
                        .success(false)
                        .message("Failed to upload " + file.getOriginalFilename())
                        .error(e.getMessage())
                        .build());
            }
        }
        return responses;
    }

    @GetMapping("/status")
    public UploadStatusResponse getUploadStatus() {
        int docCount = chatService.getDocumentCount();
        File uploadDir = new File(UPLOAD_DIR_PATH);
        String[] files = uploadDir.list();
        String lastUpload = null;
        if (files != null && files.length > 0) {
            Arrays.sort(files, Collections.reverseOrder());
            String[] parts = files[0].split("_");
            if (parts.length >= 2) {
                lastUpload = parts[0] + "_" + parts[1];
            } else {
                lastUpload = files[0];
            }
        }
        return UploadStatusResponse.builder()
                .total_documents(docCount)
                .last_upload(lastUpload)
                .storage_path(UPLOAD_DIR_PATH)
                .build();
    }

    @DeleteMapping("/document/{filename}")
    public ResponseEntity<Map<String, Object>> deleteDocument(@PathVariable("filename") String filename) {
        File file = new File(UPLOAD_DIR_PATH, filename);
        Map<String, Object> result = new HashMap<>();
        if (file.exists() && file.isFile()) {
            if (file.delete()) {
                result.put("success", true);
                result.put("message", "Document '" + filename + "' deleted");
                return ResponseEntity.ok(result);
            } else {
                result.put("success", false);
                result.put("message", "Failed to delete file");
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(result);
            }
        } else {
            result.put("success", false);
            result.put("message", "Document not found");
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(result);
        }
    }

    @GetMapping("/documents")
    public Map<String, Object> listUploadedDocuments() {
        List<Map<String, Object>> documentList = new ArrayList<>();
        File uploadDir = new File(UPLOAD_DIR_PATH);
        File[] files = uploadDir.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.isFile()) {
                    Map<String, Object> docMeta = new HashMap<>();
                    docMeta.put("filename", file.getName());
                    docMeta.put("size_bytes", file.length());
                    docMeta.put("upload_date", new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(new Date(file.lastModified())));
                    documentList.add(docMeta);
                }
            }
        }
        Map<String, Object> response = new HashMap<>();
        response.put("documents", documentList);
        response.put("total", documentList.size());
        return response;
    }
}
