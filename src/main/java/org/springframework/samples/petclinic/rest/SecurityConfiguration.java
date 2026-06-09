package org.springframework.samples.petclinic.rest;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.samples.petclinic.security.JwtAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfiguration {
    
    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;
    
    @Value("${petclinic.security.enable:false}")
    private boolean securityEnabled;
    
    /**
     * PasswordEncoder dùng BCrypt - mã hoá mật khẩu
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }
    
    /**
     * AuthenticationManager - quản lý xác thực
     */
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }
    
    /**
     * Cấu hình SecurityFilterChain - DÙNG LAMBDA DSL CHO SPRING BOOT 3.x
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        
        if (!securityEnabled) {
            // Nếu security bị tắt, cho phép tất cả
            http.csrf(csrf -> csrf.disable())
                .cors(cors -> cors.disable())
                .authorizeHttpRequests(authz -> authz
                    .anyRequest().permitAll()
                );
            return http.build();
        }
        
        // Cấu hình security khi bật - DÙNG LAMBDA DSL
        http
            // Tắt CSRF (Cross-Site Request Forgery) - API stateless không cần
            .csrf(csrf -> csrf.disable())
            
            // Cấu hình CORS (Cross-Origin Resource Sharing)
            .cors(cors -> cors.disable())
            
            // Cấu hình phân quyền cho từng endpoint
            .authorizeHttpRequests(authz -> authz
                // Cho phép truy cập không cần xác thực
                .requestMatchers("/api/login").permitAll()
                .requestMatchers("/h2-console/**").permitAll()
                .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .requestMatchers("/actuator/health").permitAll()
                // Các API còn lại cần xác thực
                .anyRequest().authenticated()
            )
            
            // Session management: stateless (không lưu session)
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            );
        
        // Thêm JWT filter vào trước UsernamePasswordAuthenticationFilter
        http.addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        
        return http.build();
    }
}