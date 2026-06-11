package org.springframework.samples.petclinic.repository.springdatajpa;

import org.springframework.context.annotation.Profile;
import org.springframework.data.repository.Repository;
import org.springframework.samples.petclinic.model.RefreshToken;
import org.springframework.samples.petclinic.repository.RefreshTokenRepository;

@Profile("spring-data-jpa")
public interface SpringDataRefreshTokenRepository extends RefreshTokenRepository, Repository<RefreshToken, Integer> {

}
