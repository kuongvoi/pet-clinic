package org.springframework.samples.petclinic.rest.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Yêu cầu đăng nhập - gửi từ client lên server")
public class LoginRequest {
    
    @Schema(description = "Tên đăng nhập", example = "admin", requiredMode = Schema.RequiredMode.REQUIRED)
    @JsonProperty("username")
    private String username;
    
    @Schema(description = "Mật khẩu dạng plaintext (sẽ được mã hoá khi so sánh)", 
            example = "admin123", requiredMode = Schema.RequiredMode.REQUIRED)
    @JsonProperty("password")
    private String password;
    
    // Constructor không tham số (cần cho Jackson deserialize)
    public LoginRequest() {
    }
    
    // Constructor có tham số
    public LoginRequest(String username, String password) {
        this.username = username;
        this.password = password;
    }
    
    // Getters và Setters
    public String getUsername() {
        return username;
    }
    
    public void setUsername(String username) {
        this.username = username;
    }
    
    public String getPassword() {
        return password;
    }
    
    public void setPassword(String password) {
        this.password = password;
    }
}