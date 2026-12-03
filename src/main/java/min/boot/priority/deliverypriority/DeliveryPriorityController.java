package min.boot.priority.deliverypriority;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/delivery-priority")
public class DeliveryPriorityController {
    private final DeliveryPriorityService service;

    public DeliveryPriorityController(DeliveryPriorityService service) {
        this.service = service;
    }

    @GetMapping
    public DeliveryPriorityDto load() {
        return service.load();
    }
}
