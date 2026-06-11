package org.springframework.samples.petclinic.rest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.samples.petclinic.model.RefreshToken;
import org.springframework.samples.petclinic.repository.RefreshTokenRepository;
import org.springframework.samples.petclinic.rest.dto.LoginRequest;
import org.springframework.samples.petclinic.rest.dto.JwtResponse;
import org.springframework.samples.petclinic.rest.dto.RefreshTokenRequest;
import org.springframework.samples.petclinic.security.JwtTokenUtil;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*", allowedHeaders = "*")  // Cho phép gọi từ domain khác
public class AuthenticationController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtTokenUtil jwtTokenUtil;

    @Autowired
    private org.springframework.samples.petclinic.security.CustomUserDetailsService userDetailsService;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    /**
     * API Login: POST /api/login
     * Body: { "username": "admin", "password": "admin" }
     * Trả về: { "token": "eyJhbG...", "type": "Bearer", "username": "admin", "roles": ["ADMIN"], "refreshToken": "..." }
     */
    @PostMapping("/login")
    public ResponseEntity<?> authenticateUser(@Valid @RequestBody LoginRequest loginRequest) {

        // Bước 1: Tạo authentication token từ username và password
        UsernamePasswordAuthenticationToken authenticationToken =
            new UsernamePasswordAuthenticationToken(
                loginRequest.getUsername(),
                loginRequest.getPassword()
            );

        // Bước 2: Xác thực
        // AuthenticationManager sẽ gọi đến CustomUserDetailsService và PasswordEncoder
        Authentication authentication = authenticationManager.authenticate(authenticationToken);

        // Bước 3: Lưu authentication vào SecurityContext (cho session hiện tại)
        SecurityContextHolder.getContext().setAuthentication(authentication);

        // Bước 4: Lấy UserDetails từ authentication object
        UserDetails userDetails = (UserDetails) authentication.getPrincipal();

        // Bước 5: Tạo JWT access token + refresh token
        String jwtToken = jwtTokenUtil.generateToken(userDetails);
        RefreshToken refreshToken = createRefreshToken(userDetails.getUsername());

        // Bước 6: Lấy danh sách roles
        List<String> roles = userDetails.getAuthorities().stream()
                .map(item -> item.getAuthority())
                .collect(Collectors.toList());

        // Bước 7: Trả về response
        return ResponseEntity.ok(new JwtResponse(jwtToken, userDetails.getUsername(), roles, refreshToken.getToken()));
    }

    /**
     * API Refresh Token: POST /api/refresh-token
     * Body: { "refreshToken": "..." }
     * Trả về: access token mới + refresh token mới (rotation)
     */
    @PostMapping("/refresh-token")
    public ResponseEntity<?> refreshToken(@Valid @RequestBody RefreshTokenRequest request) {
        RefreshToken storedToken = refreshTokenRepository.findByToken(request.getRefreshToken())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token không hợp lệ"));

        if (storedToken.isRevoked() || storedToken.getExpiryDate().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token đã hết hạn hoặc đã bị thu hồi");
        }

        // Thu hồi refresh token cũ (rotation)
        storedToken.setRevoked(true);
        refreshTokenRepository.save(storedToken);

        UserDetails userDetails = userDetailsService.loadUserByUsername(storedToken.getUsername());

        String newAccessToken = jwtTokenUtil.generateToken(userDetails);
        RefreshToken newRefreshToken = createRefreshToken(userDetails.getUsername());

        List<String> roles = userDetails.getAuthorities().stream()
                .map(item -> item.getAuthority())
                .collect(Collectors.toList());

        return ResponseEntity.ok(new JwtResponse(newAccessToken, userDetails.getUsername(), roles, newRefreshToken.getToken()));
    }

    /**
     * API Logout: POST /api/logout
     * Body: { "refreshToken": "..." }
     * Thu hồi refresh token để không thể dùng để lấy access token mới nữa.
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshTokenRequest request) {
        refreshTokenRepository.findByToken(request.getRefreshToken())
            .ifPresent(storedToken -> {
                storedToken.setRevoked(true);
                refreshTokenRepository.save(storedToken);
            });
        return ResponseEntity.noContent().build();
    }

    private RefreshToken createRefreshToken(String username) {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken(jwtTokenUtil.generateRefreshToken());
        refreshToken.setUsername(username);
        refreshToken.setExpiryDate(Instant.now().plusMillis(jwtTokenUtil.getRefreshExpiration()));
        refreshToken.setRevoked(false);
        refreshToken.setCreatedAt(Instant.now());
        return refreshTokenRepository.save(refreshToken);
    }
}
