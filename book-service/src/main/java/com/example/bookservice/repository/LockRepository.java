package com.example.bookservice.repository;

import com.example.bookservice.model.DistributedLock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Repository for distributed database locking
 * 
 * Uses PESSIMISTIC_WRITE lock (SELECT FOR UPDATE) to ensure
 * only one instance can hold the lock at a time.
 * 
 * This replaces Java's synchronized keyword for multi-instance deployments.
 */
@Repository
public interface LockRepository extends JpaRepository<DistributedLock, String> {

    /**
     * Acquires a lock by name using SELECT FOR UPDATE.
     * This blocks other transactions until the lock is released.
     * 
     * @param lockName The name of the lock to acquire
     * @return The lock if it exists
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM DistributedLock l WHERE l.lockName = :lockName")
    Optional<DistributedLock> findByLockNameWithLock(@Param("lockName") String lockName);
}
