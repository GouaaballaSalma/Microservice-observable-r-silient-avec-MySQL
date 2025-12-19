package com.example.bookservice.model;

import jakarta.persistence.*;

/**
 * DistributedLock entity - Used for database-level locking
 * 
 * WHY: In multi-instance deployments, Java's synchronized keyword
 * only works within a single JVM. When you have multiple instances
 * (book-service-1, book-service-2, book-service-3), each has its
 * own JVM, so synchronized doesn't help.
 * 
 * SOLUTION: Use database-level locking with SELECT FOR UPDATE.
 * All instances share the same database, so the lock is truly distributed.
 */
@Entity
@Table(name = "distributed_locks")
public class DistributedLock {

    @Id
    private String lockName;

    @Column(nullable = false)
    private String lockedBy;

    @Column(nullable = false)
    private Long lockedAt;

    // Constructors
    public DistributedLock() {
    }

    public DistributedLock(String lockName, String lockedBy) {
        this.lockName = lockName;
        this.lockedBy = lockedBy;
        this.lockedAt = System.currentTimeMillis();
    }

    // Getters and Setters
    public String getLockName() {
        return lockName;
    }

    public void setLockName(String lockName) {
        this.lockName = lockName;
    }

    public String getLockedBy() {
        return lockedBy;
    }

    public void setLockedBy(String lockedBy) {
        this.lockedBy = lockedBy;
    }

    public Long getLockedAt() {
        return lockedAt;
    }

    public void setLockedAt(Long lockedAt) {
        this.lockedAt = lockedAt;
    }
}
