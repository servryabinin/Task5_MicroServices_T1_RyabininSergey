package ru.example.micro.logging.aspect;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import ru.example.micro.logging.model.MetricLog;
import ru.example.micro.logging.repository.MetricLogRepository;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

@Aspect
@Component
public class MetricAspect {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final MetricLogRepository metricLogRepository;
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${logging.service-name}")
    private String serviceName; // имя микросервиса

    @Value("${metric.limit-ms}")
    private long limitMs; // лимит из application.yml

    public MetricAspect(KafkaTemplate<String, String> kafkaTemplate,
                        MetricLogRepository metricLogRepository) {
        this.kafkaTemplate = kafkaTemplate;
        this.metricLogRepository = metricLogRepository;
    }

    @Around("@annotation(ru.example.micro.logging.annotation.Metric)")
    public Object measureExecutionTime(ProceedingJoinPoint joinPoint) throws Throwable {
        long start = System.currentTimeMillis();

        Object result = joinPoint.proceed();

        long duration = System.currentTimeMillis() - start;

        if (duration > limitMs) {
            // Формируем сообщение
            Map<String, Object> message = new HashMap<>();
            message.put("timestamp", LocalDateTime.now().toString());
            message.put("serviceName", serviceName);
            message.put("methodSignature", joinPoint.getSignature().toLongString());
            message.put("executionTimeMs", duration);
            if (joinPoint.getArgs() != null && joinPoint.getArgs().length > 0) {
                message.put("parameters", Arrays.toString(joinPoint.getArgs()));
            }
            message.put("type", "WARNING");

            try {
                // Отправляем сообщение в Kafka
                kafkaTemplate.send("service_logs", serviceName, mapper.writeValueAsString(message));
            } catch (Exception e) {
                // Если Kafka недоступна — fallback в БД
                MetricLog log = new MetricLog();
                log.setServiceName(serviceName);
                log.setType("WARNING");
                log.setMethodSignature(joinPoint.getSignature().toLongString());
                log.setExecutionTimeMs(duration);
                if (joinPoint.getArgs() != null && joinPoint.getArgs().length > 0) {
                    log.setInputParams(Arrays.toString(joinPoint.getArgs()));
                }
                log.setTimestamp(LocalDateTime.now());
                metricLogRepository.save(log);
            }

            // Выводим в консоль для наглядности
            System.out.println("[MetricAspect][WARNING][" + serviceName + "] " + message);
        }

        return result;
    }
}
