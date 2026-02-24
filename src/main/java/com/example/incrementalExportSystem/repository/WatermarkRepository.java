package com.example.incrementalExportSystem.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

import com.example.incrementalExportSystem.entity.Watermark;

@Repository
public interface WatermarkRepository extends JpaRepository<Watermark, Long> {
    Optional<Watermark> findByConsumerId(String consumerId);
}
