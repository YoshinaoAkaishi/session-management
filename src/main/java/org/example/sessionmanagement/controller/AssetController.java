package org.example.sessionmanagement.controller;

import java.nio.charset.StandardCharsets;

import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * S3 に置かれた静的資材を取得して返すコントローラー。
 * ログインしている（セッションに login-status がある）ときだけ取得できる。
 * 例: GET /api/assets/welcome.html
 */
@RestController
@RequestMapping("/api/assets")
public class AssetController {
    private static final Logger log = LoggerFactory.getLogger(AssetController.class);

    private final HttpSession httpSession;
    private final RestClient restClient;
    private final String referer;

    public AssetController(HttpSession httpSession,
                           RestClient.Builder builder,
                           @Value("${assets.base-url}") String baseUrl,
                           @Value("${assets.referer}") String referer) {
        this.httpSession = httpSession;
        this.restClient = builder.baseUrl(baseUrl).build();
        this.referer = referer;
    }

    @GetMapping("/{fileName}")
    ResponseEntity<byte[]> get(@PathVariable String fileName) {
        // ログインしていなければ 401 を返す（ログイン状態は UserController の /login でセッションに保存される）
        if (this.httpSession.getAttribute("login-status") == null) {
            return textResponse(HttpStatus.UNAUTHORIZED, "ログインしてください（/api/users/login）");
        }

        try {
            ResponseEntity<byte[]> s3Response = this.restClient.get()
                    .uri("/{fileName}", fileName)
                    // TODO: S3 へのリクエストに Referer ヘッダーを付与する
                    .retrieve()
                    .toEntity(byte[].class);

            MediaType contentType = s3Response.getHeaders().getContentType();
            return ResponseEntity.ok()
                    .contentType(contentType != null ? contentType : MediaType.APPLICATION_OCTET_STREAM)
                    .body(s3Response.getBody());
        } catch (RestClientResponseException e) {
            log.warn("S3 から {} を取得できませんでした: {}", fileName, e.getStatusCode());
            return textResponse(e.getStatusCode(), "S3 から取得できませんでした: " + e.getStatusCode());
        }
    }

    private static ResponseEntity<byte[]> textResponse(HttpStatusCode status, String message) {
        return ResponseEntity.status(status)
                .contentType(new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8))
                .body(message.getBytes(StandardCharsets.UTF_8));
    }
}
