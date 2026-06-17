package com.budgetlens.infrastructure.persistence;

import com.budgetlens.domain.model.UserCorrection;
import com.budgetlens.domain.port.UserCorrectionRepository;
import com.budgetlens.infrastructure.persistence.jpa.UserCorrectionJpaRepository;
import com.budgetlens.infrastructure.persistence.mapper.UserCorrectionMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class UserCorrectionRepositoryImpl implements UserCorrectionRepository {

    private final UserCorrectionJpaRepository jpa;

    public UserCorrectionRepositoryImpl(UserCorrectionJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public UserCorrection save(UserCorrection correction) {
        return UserCorrectionMapper.toDomain(jpa.save(UserCorrectionMapper.toEntity(correction)));
    }

    @Override
    public Optional<UserCorrection> findByUserIdAndDescriptionPattern(UUID userId, String normalizedPattern) {
        return jpa.findByUserIdAndTransactionDescriptionPattern(userId, normalizedPattern)
                .map(UserCorrectionMapper::toDomain);
    }

    @Override
    public Optional<UserCorrection> findMatchingByPrefix(UUID userId, String normalizedDescription) {
        var matches = jpa.findMatchingByUserIdAndDescription(userId, normalizedDescription);
        return matches.isEmpty()
                ? Optional.empty()
                : Optional.of(UserCorrectionMapper.toDomain(matches.get(0)));
    }

    @Override
    public List<UserCorrection> findAllByUserId(UUID userId) {
        return jpa.findAllByUserId(userId).stream().map(UserCorrectionMapper::toDomain).toList();
    }
}
