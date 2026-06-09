package org.springframework.samples.petclinic.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    
    @Autowired
    private JwtTokenUtil jwtTokenUtil;
    
    @Autowired
    private UserDetailsService userDetailsService;
    
    /**
     * Mỗi request HTTP đều chạy qua method này
     * Nhiệm vụ: kiểm tra token, nếu hợp lệ thì set authentication vào SecurityContext
     */
    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        
        // Bước 1: Lấy header Authorization
        final String authorizationHeader = request.getHeader("Authorization");
        
        String username = null;
        String jwtToken = null;
        
        // Bước 2: Kiểm tra header có chứa Bearer token không
        // Header đúng định dạng: "Authorization: Bearer eyJhbGciOiJIUzI1NiIs..."
        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            jwtToken = authorizationHeader.substring(7);  // Cắt bỏ "Bearer " (7 ký tự)
            username = jwtTokenUtil.getUsernameFromToken(jwtToken);
        }
        
        // Bước 3: Nếu có username và chưa có authentication trong context
        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            // Load thông tin user từ database
            UserDetails userDetails = this.userDetailsService.loadUserByUsername(username);
            
            // Bước 4: Kiểm tra token hợp lệ
            if (jwtTokenUtil.validateToken(jwtToken, userDetails)) {
                // Tạo authentication token
                UsernamePasswordAuthenticationToken authenticationToken =
                    new UsernamePasswordAuthenticationToken(
                        userDetails,
                        null,  // credentials (không cần password)
                        userDetails.getAuthorities()
                    );
                
                // Gắn thêm thông tin request
                authenticationToken.setDetails(
                    new WebAuthenticationDetailsSource().buildDetails(request)
                );
                
                // Lưu authentication vào SecurityContext
                // Sau này các Controller có thể lấy thông tin user qua SecurityContextHolder
                SecurityContextHolder.getContext().setAuthentication(authenticationToken);
            }
        }
        
        // Bước 5: Cho request đi tiếp sang filter khác hoặc controller
        filterChain.doFilter(request, response);
    }
}