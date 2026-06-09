package org.springframework.samples.petclinic.config;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;
import jakarta.annotation.PostConstruct;

@Configuration
public class DotenvConfig {
    
    @PostConstruct  // Chạy NGAY khi Spring khởi động, trước khi đọc properties
    public void loadEnv() {
        // Đọc file .env từ thư mục gốc project
        Dotenv dotenv = Dotenv.configure()
                .directory("./")           // Thư mục gốc dự án
                .ignoreIfMissing()        // Không lỗi nếu thiếu file .env
                .load();
        
        // Đưa từng biến từ .env vào System properties
        dotenv.entries().forEach(entry -> {
            String key = entry.getKey();
            String value = entry.getValue();
            System.setProperty(key, value);
            // System.out.println("✅ Loaded from .env: " + key + "=" + maskValue(key, value));
        });
    }
    
    // Che giá trị nhạy cảm khi in log
    private String maskValue(String key, String value) {
        if (key.contains("SECRET") || key.contains("PASSWORD")) {
            if (value.length() > 8) {
                return value.substring(0, 4) + "****" + value.substring(value.length() - 4);
            }
            return "****";
        }
        return value;
    }
}