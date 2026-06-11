package org.springframework.samples.petclinic.repository;

import java.util.Optional;

import org.springframework.dao.DataAccessException;
import org.springframework.samples.petclinic.model.RefreshToken;

public interface RefreshTokenRepository {

    RefreshToken save(RefreshToken refreshToken) throws DataAccessException;

    Optional<RefreshToken> findByToken(String token) throws DataAccessException;
}
