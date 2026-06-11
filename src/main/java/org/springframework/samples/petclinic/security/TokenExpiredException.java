package org.springframework.samples.petclinic.security;

/**
 * Ném ra khi refresh token đã hết hạn (expiryDate đã qua) nhưng chưa bị thu hồi.
 */
public class TokenExpiredException extends RuntimeException {

    public TokenExpiredException(String message) {
        super(message);
    }
}
