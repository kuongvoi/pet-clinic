package org.springframework.samples.petclinic.security;

import java.time.Instant;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.samples.petclinic.model.RefreshToken;
import org.springframework.samples.petclinic.repository.RefreshTokenRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Xử lý việc cấp phát, làm mới (rotation) và thu hồi refresh token.
 */
@Service
public class RefreshTokenService {

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserDetailsService userDetailsService;

    @Autowired
    private JwtTokenUtil jwtTokenUtil;

    /**
     * Tạo và lưu một refresh token mới cho user.
     */
    public RefreshToken issueRefreshToken(String username) {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken(jwtTokenUtil.generateRefreshToken());
        refreshToken.setUsername(username);
        refreshToken.setExpiryDate(Instant.now().plusMillis(jwtTokenUtil.getRefreshExpiration()));
        refreshToken.setRevoked(false);
        refreshToken.setCreatedAt(Instant.now());
        return refreshTokenRepository.save(refreshToken);
    }

    /**
     * Xác thực refresh token và cấp access token + refresh token mới (rotation).
     *
     * @throws SecurityException nếu token không tồn tại, đã bị thu hồi, user không tồn tại hoặc bị vô hiệu hóa
     * @throws TokenExpiredException nếu token đã hết hạn (chưa bị thu hồi)
     */
    public RefreshTokenResult refreshAccessToken(String requestToken) {
        RefreshToken storedToken = refreshTokenRepository.findByToken(requestToken)
            .orElseThrow(() -> new SecurityException("Refresh token không hợp lệ"));

        if (storedToken.isRevoked()) {
            throw new SecurityException("Refresh token đã bị thu hồi");
        }

        if (storedToken.getExpiryDate().isBefore(Instant.now())) {
            throw new TokenExpiredException("Refresh token đã hết hạn");
        }

        UserDetails userDetails;
        try {
            userDetails = userDetailsService.loadUserByUsername(storedToken.getUsername());
        } catch (UsernameNotFoundException ex) {
            throw new SecurityException("Tài khoản không tồn tại");
        }

        if (!userDetails.isEnabled()) {
            throw new SecurityException("Tài khoản đã bị vô hiệu hóa");
        }

        // Thu hồi refresh token cũ (rotation)
        storedToken.setRevoked(true);
        refreshTokenRepository.save(storedToken);

        String newAccessToken = jwtTokenUtil.generateToken(userDetails);
        RefreshToken newRefreshToken = issueRefreshToken(userDetails.getUsername());

        return new RefreshTokenResult(newAccessToken, newRefreshToken.getToken(), userDetails);
    }

    /**
     * Thu hồi refresh token (dùng cho logout). Idempotent nếu token không tồn tại.
     */
    public void revoke(String token) {
        refreshTokenRepository.findByToken(token)
            .ifPresent(storedToken -> {
                storedToken.setRevoked(true);
                refreshTokenRepository.save(storedToken);
            });
    }
}
