package org.springframework.samples.petclinic.rest.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(description = "Phản hồi đăng nhập - server trả về token cho client")
public class JwtResponse {
    
    @Schema(description = "JWT token - chuỗi mã hoá chứa thông tin user", requiredMode = Schema.RequiredMode.REQUIRED)
    @JsonProperty("token")
    private String token;
    
    @Schema(description = "Loại token (Bearer - dùng trong header Authorization)", example = "Bearer")
    @JsonProperty("type")
    private String type = "Bearer";
    
    @Schema(description = "Tên đăng nhập", example = "admin")
    @JsonProperty("username")
    private String username;
    
    @Schema(description = "Danh sách quyền của user", example = "[\"OWNER_ADMIN\", \"VET_ADMIN\"]")
    @JsonProperty("roles")
    private List<String> roles;

    @Schema(description = "Refresh token - dùng để lấy access token mới khi access token hết hạn", requiredMode = Schema.RequiredMode.REQUIRED)
    @JsonProperty("refreshToken")
    private String refreshToken;

    public JwtResponse(String token, String username, List<String> roles, String refreshToken) {
        this.token = token;
        this.username = username;
        this.roles = roles;
        this.refreshToken = refreshToken;
    }
    
    // Getters và Setters
    public String getToken() {
        return token;
    }
    
    public void setToken(String token) {
        this.token = token;
    }
    
    public String getType() {
        return type;
    }
    
    public void setType(String type) {
        this.type = type;
    }
    
    public String getUsername() {
        return username;
    }
    
    public void setUsername(String username) {
        this.username = username;
    }
    
    public List<String> getRoles() {
        return roles;
    }

    public void setRoles(List<String> roles) {
        this.roles = roles;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }
}