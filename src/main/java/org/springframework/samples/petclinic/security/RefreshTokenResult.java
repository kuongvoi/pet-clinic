package org.springframework.samples.petclinic.security;

import org.springframework.security.core.userdetails.UserDetails;

/**
 * Kết quả của việc làm mới access token: access token mới, refresh token mới (rotation),
 * và thông tin user (dùng để lấy roles).
 */
public record RefreshTokenResult(String accessToken, String refreshToken, UserDetails userDetails) {
}
