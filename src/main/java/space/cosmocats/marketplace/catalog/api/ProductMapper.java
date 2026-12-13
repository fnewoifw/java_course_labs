package space.cosmocats.marketplace.catalog.api;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import space.cosmocats.marketplace.catalog.api.dto.MoneyDto;
import space.cosmocats.marketplace.catalog.api.dto.PriceQuoteResponse;
import space.cosmocats.marketplace.catalog.api.dto.ProductRequest;
import space.cosmocats.marketplace.catalog.api.dto.ProductResponse;
import space.cosmocats.marketplace.catalog.application.pricing.PriceQuote;
import space.cosmocats.marketplace.catalog.domain.Product;
import space.cosmocats.marketplace.catalog.domain.ProductDraft;
import space.cosmocats.marketplace.shared.domain.Money;

/**
 * Field names match on both sides, so MapStruct generates everything:
 * {@code MoneyDto <-> Money} goes through the record constructors, {@code String <-> Currency} is a built-in conversion.
 */
@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface ProductMapper {

    ProductDraft toDraft(ProductRequest request);

    ProductResponse toResponse(Product product);

    PriceQuoteResponse toResponse(PriceQuote quote);

    /** Money.plus and Money.times return a new Money, so MapStruct takes them for fluent setters; they are not fields. */
    @Mapping(target = "plus", ignore = true)
    @Mapping(target = "times", ignore = true)
    Money toMoney(MoneyDto money);
}
