package org.springframework.samples.petclinic.rest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.samples.petclinic.model.User;
import org.springframework.samples.petclinic.service.UserService;

import jakarta.validation.Valid;

@RestController
@CrossOrigin
@RequestMapping("/api")
public class UserRestController {
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private PasswordEncoder passwordEncoder;  // THÊM VÀO: inject PasswordEncoder
    
    // Các method khác giữ nguyên (getUser, updateUser, deleteUser)
    
    /**
     * SỬA: Tạo user mới - password sẽ được mã hoá trước khi lưu
     * POST /api/users
     */
    @PostMapping(value = "/users", produces = "application/json")
    public ResponseEntity<User> createUser(@Valid @RequestBody User user) {
        
        // ===== PHẦN QUAN TRỌNG: MÃ HOÁ PASSWORD =====
        // Lấy password plaintext từ client
        String plainPassword = user.getPassword();
        
        // Mã hoá password bằng BCrypt
        String encodedPassword = passwordEncoder.encode(plainPassword);
        
        // Gán lại password đã mã hoá vào user object
        user.setPassword(encodedPassword);
        // ===== KẾT THÚC MÃ HOÁ =====
        
        // Lưu user vào database
        this.userService.saveUser(user);
        
        // Trả về response (lưu ý: password trong response vẫn là plaintext nếu không xử lý)
        // Có thể set password thành null trước khi trả về để bảo mật
        user.setPassword(null);  // Không trả password về client
        
        return new ResponseEntity<>(user, HttpStatus.CREATED);
    }
}