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
import java.util.function.Function;

@Component
public class JwtTokenUtil {
    
    // Lấy secret key từ application.properties (sẽ set qua biến môi trường)
    @Value("${jwt.secret}")
    private String secret;
    
    // Lấy thời gian hết hạn từ application.properties
    @Value("${jwt.expiration}")
    private Long expiration;
    
    /**
     * Lấy secret key đã được chuyển thành dạng Key object
     * Giải thích: Keys.hmacShaKeyFor() - chuyển chuỗi secret thành key dùng cho HMAC-SHA
     */
    private Key getSigningKey() {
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
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())  // Dùng secret key để giải mã
                .build()
                .parseClaimsJws(token)           // Parse token
                .getBody();                       // Lấy payload (claims)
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
                .setClaims(claims)                    // Set claims
                .setSubject(subject)                  // Set username
                .setIssuedAt(now)                     // Thời gian tạo
                .setExpiration(expiryDate)            // Thời gian hết hạn
                .signWith(getSigningKey(), SignatureAlgorithm.HS512)  // Ký token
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
}