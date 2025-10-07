package ru.example.micro.logging.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import ru.example.micro.logging.model.MetricLog;

@Repository
public interface MetricLogRepository extends JpaRepository<MetricLog, Long> {
}
