package space.cosmocats.marketplace.web.dto;

import java.util.UUID;
import lombok.Data;

@Data
public class ProductDto {
    private UUID id;
    private String name;
    private String description;
    private Double price;
    private UUID categoryId;
    private Integer stock;
}
