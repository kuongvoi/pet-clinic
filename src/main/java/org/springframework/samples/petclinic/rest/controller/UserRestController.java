package org.springframework.samples.petclinic.rest.controller;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.samples.petclinic.mapper.UserMapper;
import org.springframework.samples.petclinic.model.User;
import org.springframework.samples.petclinic.rest.api.UsersApi;
import org.springframework.samples.petclinic.rest.dto.UserDto;
import org.springframework.samples.petclinic.service.UserService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
@RestController
@CrossOrigin(exposedHeaders = "errors, content-type")
@RequestMapping("api")
public class UserRestController implements UsersApi {

    @Autowired
    private UserService userService;
    
    @Autowired
    private PasswordEncoder passwordEncoder;

    // public UserRestController(UserService userService, UserMapper userMapper) {
    //     this.userService = userService;
    //     this.userMapper = userMapper;
    // }


    // @PreAuthorize( "hasRole(@roles.ADMIN)" )
    // @Override
    // public ResponseEntity<UserDto> addUser(UserDto userDto) {
    //     HttpHeaders headers = new HttpHeaders();
    //     User user = userMapper.toUser(userDto);
    //     this.userService.saveUser(user);
    //     return new ResponseEntity<>(userMapper.toUserDto(user), headers, HttpStatus.CREATED);
    // }

    @PreAuthorize("hasRole(@roles.ADMIN)")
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

        // Trả về response (lưu ý: password trong response vẫn là plaintext nếu không xử
        // lý)
        // Có thể set password thành null trước khi trả về để bảo mật
        user.setPassword(null); // Không trả password về client

        return new ResponseEntity<>(user, HttpStatus.CREATED);
    }
}