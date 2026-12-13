package space.cosmocats.marketplace.mapper;

import space.cosmocats.marketplace.domain.Product;
import space.cosmocats.marketplace.web.dto.ProductDto;

public class ProductMapper {

    public ProductDto toProductDto(Product product) {
        ProductDto dto = new ProductDto();
        dto.setId(product.getId());
        dto.setName(product.getName());
        dto.setDescription(product.getDescription());
        dto.setPrice(product.getPrice());
        dto.setCategoryId(product.getCategoryId());
        dto.setStock(product.getStock());
        return dto;
    }

    public Product toProduct(ProductDto dto) {
        Product product = new Product();
        product.setId(dto.getId());
        product.setName(dto.getName());
        product.setDescription(dto.getDescription());
        product.setPrice(dto.getPrice());
        product.setCategoryId(dto.getCategoryId());
        product.setStock(dto.getStock());
        return product;
    }
}
