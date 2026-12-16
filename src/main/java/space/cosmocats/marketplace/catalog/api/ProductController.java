package space.cosmocats.marketplace.catalog.api;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.net.URI;
import java.util.Currency;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import space.cosmocats.marketplace.catalog.api.dto.PageParams;
import space.cosmocats.marketplace.catalog.api.dto.PriceQuoteResponse;
import space.cosmocats.marketplace.catalog.api.dto.ProductRequest;
import space.cosmocats.marketplace.catalog.api.dto.ProductResponse;
import space.cosmocats.marketplace.catalog.api.validation.IsoCurrency;
import space.cosmocats.marketplace.catalog.application.ProductService;
import space.cosmocats.marketplace.catalog.application.pricing.PriceQuoteService;
import space.cosmocats.marketplace.catalog.domain.Product;
import space.cosmocats.marketplace.shared.web.PageDto;

@RestController
@RequestMapping("/api/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final PriceQuoteService priceQuoteService;
    private final ProductMapper productMapper;

    @GetMapping
    public PageDto<ProductResponse> list(@Valid @ModelAttribute PageParams params) {
        return PageDto.of(productService.list(params.toSpec()), productMapper::toResponse);
    }

    @GetMapping("/{id}")
    public ProductResponse get(@PathVariable UUID id) {
        return productMapper.toResponse(productService.get(id));
    }

    /** The product's price in another currency, converted at the latest rate of the external provider. */
    @GetMapping("/{id}/price")
    public PriceQuoteResponse price(@PathVariable UUID id,
                                    @RequestParam @NotBlank(message = "is required") @IsoCurrency String currency) {
        return productMapper.toResponse(priceQuoteService.quote(id, Currency.getInstance(currency)));
    }

    @PostMapping
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        Product created = productService.create(productMapper.toDraft(request));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(productMapper.toResponse(created));
    }

    @PutMapping("/{id}")
    public ProductResponse replace(@PathVariable UUID id, @Valid @RequestBody ProductRequest request) {
        return productMapper.toResponse(productService.replace(id, productMapper.toDraft(request)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        productService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
