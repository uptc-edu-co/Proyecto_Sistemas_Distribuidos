package co.edu.uptc.ms_contracts.messaging;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import co.edu.uptc.shared.messaging.dto.EventDTO;
import co.edu.uptc.shared.messaging.publisher.BasePublisher;

@Component
public class ContractEventPublisher extends BasePublisher {

    public ContractEventPublisher(KafkaTemplate<String, EventDTO> kafkaTemplate) {
        super(kafkaTemplate);
    }

    public void sendAuditLog(String action, UUID id, Long contractNumber, UUID supplierId,
                             String subject, LocalDate startDate, LocalDate endDate, BigDecimal budget,
                             String status, Integer version, LocalDateTime createdAt,
                             String changedBy, String role) {

        Map<String, Object> data = new HashMap<>();
        data.put("id", id.toString());
        data.put("contractNumber", contractNumber);
        data.put("supplierId", supplierId.toString());
        data.put("subject", subject);
        data.put("startDate", startDate != null ? startDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() : null);
        data.put("endDate", endDate != null ? endDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() : null);
        data.put("budget", budget);
        data.put("status", status);
        data.put("version", version);
        data.put("createdAt", createdAt != null ? createdAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() : null);
        data.put("changedBy", changedBy);
        data.put("role", role);

        EventDTO event = new EventDTO();
        event.setAction(action);
        event.setServiceOrigin("ms-contracts");
        event.setData(data);

        try {
            publish("audit.events", event);
        } catch (Exception e) {
            System.err.println("Error sending to kafka: " + e.getMessage());
        }
    }
}