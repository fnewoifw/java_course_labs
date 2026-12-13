package space.cosmocats.marketplace.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Order {
    private UUID id;
    @Builder.Default
    private List<LineItem> items = new ArrayList<>();
    private OrderStatus status;
    private Double total;
}
