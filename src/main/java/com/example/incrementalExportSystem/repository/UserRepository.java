package com.example.incrementalExportSystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import jakarta.persistence.QueryHint;
import static org.hibernate.jpa.HibernateHints.HINT_FETCH_SIZE;
import java.util.stream.Stream;
import java.time.ZonedDateTime;

import com.example.incrementalExportSystem.entity.User;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    @QueryHints(value = {
            @QueryHint(name = HINT_FETCH_SIZE, value = "2000")
    })
    @Query("SELECT u FROM User u WHERE u.isDeleted = false")
    Stream<User> streamAllNonDeletedUsers();

    @QueryHints(value = {
            @QueryHint(name = HINT_FETCH_SIZE, value = "2000")
    })
    @Query("SELECT u FROM User u WHERE u.updatedAt > :lastExportedAt AND u.isDeleted = false")
    Stream<User> streamIncrementalUsers(ZonedDateTime lastExportedAt);

    @QueryHints(value = {
            @QueryHint(name = HINT_FETCH_SIZE, value = "2000")
    })
    @Query("SELECT u FROM User u WHERE u.updatedAt > :lastExportedAt")
    Stream<User> streamDeltaUsers(ZonedDateTime lastExportedAt);
}
