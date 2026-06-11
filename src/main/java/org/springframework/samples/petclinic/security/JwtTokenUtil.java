package org.springframework.samples.petclinic.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import javax.crypto.SecretKey;

@Component
public class JwtTokenUtil {
    
    // Lấy secret key từ application.properties (sẽ set qua biến môi trường)
    @Value("${jwt.secret}")
    private String secret;
    
    // Lấy thời gian hết hạn từ application.properties
    @Value("${jwt.expiration}")
    private Long expiration;

    // Lấy thời gian hết hạn của refresh token từ application.properties
    @Value("${jwt.refresh-expiration}")
    private Long refreshExpiration;
    
    /**
     * Lấy secret key đã được chuyển thành dạng Key object
     * Giải thích: Keys.hmacShaKeyFor() - chuyển chuỗi secret thành key dùng cho HMAC-SHA
     */
    private SecretKey getSigningKey() {
        byte[] keyBytes = secret.getBytes();
        return Keys.hmacShaKeyFor(keyBytes);
    }
    
    /**
     * Lấy username từ token
     * Giải thích: subject trong JWT thường chứa username hoặc ID của user
     */
    public String getUsernameFromToken(String token) {
        return getClaimFromToken(token, Claims::getSubject);
    }
    
    /**
     * Lấy thời gian hết hạn từ token
     */
    public Date getExpirationDateFromToken(String token) {
        return getClaimFromToken(token, Claims::getExpiration);
    }
    
    /**
     * Lấy một claim (thông tin) bất kỳ từ token
     * @param <T> Kiểu dữ liệu trả về
     * @param token JWT token
     * @param claimsResolver Hàm để lấy claim cụ thể
     */
    public <T> T getClaimFromToken(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = getAllClaimsFromToken(token);
        return claimsResolver.apply(claims);
    }
    
    /**
     * Giải mã token để lấy tất cả claims
     * Nếu token hết hạn hoặc bị sửa đổi, sẽ ném exception
     */
    private Claims getAllClaimsFromToken(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())  // Dùng secret key để giải mã
                .build()
                .parseSignedClaims(token)           // Parse token
                .getPayload();                       // Lấy payload (claims)
    }
    
    /**
     * Kiểm tra token đã hết hạn chưa
     * @return true nếu đã hết hạn, false nếu còn hiệu lực
     */
    private Boolean isTokenExpired(String token) {
        final Date expiration = getExpirationDateFromToken(token);
        return expiration.before(new Date());  // So sánh với thời gian hiện tại
    }
    
    /**
     * Tạo token mới từ UserDetails (đã load từ database)
     * @param userDetails Thông tin user (username, password, authorities)
     * @return JWT token dạng String
     */
    public String generateToken(UserDetails userDetails) {
        Map<String, Object> claims = new HashMap<>();
        // Có thể thêm các claims khác vào đây nếu cần
        // Ví dụ: claims.put("roles", userDetails.getAuthorities());
        return doGenerateToken(claims, userDetails.getUsername());
    }
    
    /**
     * Thực hiện tạo token với các thông số
     * @param claims Các thông tin muốn nhúng vào token
     * @param subject Username
     */
    private String doGenerateToken(Map<String, Object> claims, String subject) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expiration);
        
        return Jwts.builder()
                .claims(claims)                    // Set claims
                .subject(subject)                  // Set username
                .issuedAt(now)                     // Thời gian tạo
                .expiration(expiryDate)            // Thời gian hết hạn
                .signWith(getSigningKey())  // Ký token
                .compact();                           // Tạo chuỗi token
    }
    
    /**
     * Xác thực token có hợp lệ không
     * Kiểm tra: username trong token khớp với UserDetails không? Token hết hạn chưa?
     */
    public Boolean validateToken(String token, UserDetails userDetails) {
        final String username = getUsernameFromToken(token);
        return (username.equals(userDetails.getUsername()) && !isTokenExpired(token));
    }

    /**
     * Sinh refresh token mới
     * Refresh token là một chuỗi ngẫu nhiên (opaque), không phải JWT,
     * được lưu trong database để có thể thu hồi (revoke) khi cần.
     */
    public String generateRefreshToken() {
        return UUID.randomUUID().toString();
    }

    /**
     * Lấy thời gian sống (ms) của refresh token, dùng để tính expiry date khi lưu DB
     */
    public Long getRefreshExpiration() {
        return refreshExpiration;
    }
}