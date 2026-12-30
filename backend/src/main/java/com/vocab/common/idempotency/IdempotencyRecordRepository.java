package com.vocab.common.idempotency;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IdempotencyRecordRepository extends JpaRepository<IdempotencyRecord, String> {

    Optional<IdempotencyRecord> findByRequestTypeAndIdempotencyKey(
            String requestType,
            String idempotencyKey
    );
}
