package com.securitypatrol.backend.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

public class JwtUtil {

    private static final String SECRET =
            "SUPER_SECURE_SECRET_KEY_CHANGE_THIS_1234567890";

    private static final long EXPIRATION_SECONDS = 60 * 60 * 24; // 24h

    public static String generateToken(Long guardId) {
        long now = Instant.now().getEpochSecond();
        long exp = now + EXPIRATION_SECONDS;

        String header = base64Json("{\"alg\":\"HS256\",\"typ\":\"JWT\"}");
        String payload = base64Json(
                "{\"sub\":\"" + guardId + "\",\"iat\":" + now + ",\"exp\":" + exp + "}"
        );

        String signature = hmacSha256(header + "." + payload, SECRET);

        return header + "." + payload + "." + signature;
    }

    public static Long extractGuardId(String token) {
        String[] parts = token.split("\\.");
        String payloadJson = new String(
                Base64.getUrlDecoder().decode(parts[1]),
                StandardCharsets.UTF_8
        );

        return Long.valueOf(
                payloadJson.split("\"sub\":\"")[1].split("\"")[0]
        );
    }

    private static String base64Json(String json) {
        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    private static String hmacSha256(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(
                    secret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            ));
            return Base64.getUrlEncoder()
                    .withoutPadding()
                    .encodeToString(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new RuntimeException("JWT signing failed", e);
        }
    }
}
