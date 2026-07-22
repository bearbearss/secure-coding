package com.tinyshop.common.storage;

import com.tinyshop.common.config.AppProperties;
import com.tinyshop.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

/**
 * 업로드 파일 검증 및 저장.
 * - 허용된 Content-Type 화이트리스트만 허용
 * - 확장자가 아닌 실제 파일 시그니처(매직바이트)를 검사해 위장 파일 업로드를 차단
 * - 저장 파일명은 원본과 무관한 UUID로 생성해 경로 조작/실행파일 업로드 위험을 제거
 */
@Service
@RequiredArgsConstructor
public class FileStorageService {

    private static final Map<String, byte[]> MAGIC_BYTES = Map.of(
            "image/jpeg", new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF},
            "image/png", new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47},
            "image/webp", new byte[]{0x52, 0x49, 0x46, 0x46}
    );

    private final AppProperties appProperties;

    public String store(MultipartFile file, String subDir) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "EMPTY_FILE", "업로드된 파일이 없습니다.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !appProperties.upload().allowedContentTypes().contains(contentType)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_FILE_TYPE",
                    "허용되지 않는 파일 형식입니다. (jpg/png/webp만 업로드 가능)");
        }
        if (file.getSize() > appProperties.upload().maxFileSizeBytes()) {
            throw new BusinessException(HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE", "파일 크기가 너무 큽니다.");
        }
        validateSignature(file, contentType);

        try {
            Path dir = Path.of(appProperties.upload().dir(), subDir).normalize();
            Files.createDirectories(dir);
            String extension = extensionFor(contentType);
            String storedName = UUID.randomUUID() + extension;
            Path target = dir.resolve(storedName).normalize();
            if (!target.startsWith(dir)) {
                // 경로 조작(Path Traversal) 방어
                throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_FILE_PATH", "잘못된 파일 경로입니다.");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/uploads/" + subDir + "/" + storedName;
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "FILE_STORE_FAILED", "파일 저장에 실패했습니다.");
        }
    }

    private void validateSignature(MultipartFile file, String contentType) {
        byte[] expected = MAGIC_BYTES.get(contentType);
        if (expected == null) {
            return;
        }
        try (InputStream in = file.getInputStream()) {
            byte[] header = in.readNBytes(expected.length);
            for (int i = 0; i < expected.length; i++) {
                if (header.length <= i || header[i] != expected[i]) {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_FILE_CONTENT",
                            "파일 내용이 확장자/형식과 일치하지 않습니다.");
                }
            }
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "INVALID_FILE_CONTENT", "파일을 읽을 수 없습니다.");
        }
    }

    private String extensionFor(String contentType) {
        return switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> "";
        };
    }
}
