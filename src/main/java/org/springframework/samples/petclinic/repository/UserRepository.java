package org.springframework.samples.petclinic.repository;

import java.util.Optional;

import org.springframework.dao.DataAccessException;
import org.springframework.samples.petclinic.model.User;

public interface UserRepository {

    void save(User user) throws DataAccessException;




    /**
     * TÌM USER THEO USERNAME - THÊM MỚI
     * 
     * @param username Tên đăng nhập cần tìm
     * @return Optional chứa User nếu tìm thấy
     */
    Optional<User> findByUsername(String username) throws DataAccessException;

    /**
     * KIỂM TRA USERNAME ĐÃ TỒN TẠI CHƯA - THÊM MỚI
     * 
     * @param username Tên đăng nhập cần kiểm tra
     * @return true nếu đã tồn tại
     */
    boolean existsByUsername(String username) throws DataAccessException;

    /**
     * TÌM TẤT CẢ USERS - THÊM MỚI (tuỳ chọn)
     */
    Iterable<User> findAll() throws DataAccessException;
}
