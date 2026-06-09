package org.springframework.samples.petclinic.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.samples.petclinic.model.Role;
import org.springframework.samples.petclinic.repository.UserRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Optional;

@Service
public class CustomUserDetailsService implements UserDetailsService {
    
    @Autowired
    private UserRepository userRepository;  // Dùng repository vừa sửa
    
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        
        // Gọi method findByUsername đã thêm
        Optional<org.springframework.samples.petclinic.model.User> optionalUser = 
            userRepository.findByUsername(username);
        
        // Kiểm tra nếu không tìm thấy
        if (!optionalUser.isPresent()) {
            throw new UsernameNotFoundException(
                "❌ Không tìm thấy user với username: '" + username + "'"
            );
        }
        
        // Lấy user từ Optional
        org.springframework.samples.petclinic.model.User petclinicUser = optionalUser.get();
        
        // Chuyển đổi roles
        Collection<SimpleGrantedAuthority> authorities = new ArrayList<>();
        if (petclinicUser.getRoles() != null) {
            for (Role role : petclinicUser.getRoles()) {
                authorities.add(new SimpleGrantedAuthority(role.getName()));
            }
        }
        
        // Trả về UserDetails object cho Spring Security
        return new User(
            petclinicUser.getUsername(),
            petclinicUser.getPassword(),
            petclinicUser.getEnabled(),
            true,  // accountNonExpired
            true,  // credentialsNonExpired
            true,  // accountNonLocked
            authorities
        );
    }
}