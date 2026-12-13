package space.cosmocats.marketplace.domain;

import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LineItem {
    private UUID productId;
    private Integer quantity;
    private Double unitPrice;
}
