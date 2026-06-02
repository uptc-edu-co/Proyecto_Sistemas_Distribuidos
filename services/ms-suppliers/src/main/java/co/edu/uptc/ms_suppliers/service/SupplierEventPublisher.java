package co.edu.uptc.ms_suppliers.service; 

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;

import co.edu.uptc.shared.messaging.dto.EventDTO;
import co.edu.uptc.shared.messaging.publisher.BasePublisher;

@Component
public class SupplierEventPublisher extends BasePublisher {

    private final ObjectMapper objectMapper;

    public SupplierEventPublisher(KafkaTemplate<String, EventDTO> kafkaTemplate, ObjectMapper objectMapper) {
        super(kafkaTemplate);
        this.objectMapper = objectMapper;
    }

    public void sendAuditLog(String action, UUID id, String nit, String name, String email, String phone, String legalRepresentative, Boolean isActive, String changedBy, String role) {
        Map<String, Object> data = new HashMap<>();
        data.put("id", id.toString());
        data.put("nit", nit);
        data.put("name", name);
        data.put("email", email);
        data.put("phone", phone);
        data.put("legalRepresentative", legalRepresentative);
        data.put("isActive", isActive);
        data.put("changedBy", changedBy);
        data.put("role", role);

        EventDTO event = new EventDTO();
        event.setAction(action);
        event.setServiceOrigin("ms-suppliers");
        event.setData(data);

        try {
            publish("audit.events", event);
        } catch (Exception e) {
            System.err.println("Error enviando a Kafka: " + e.getMessage());
        }
    }
}