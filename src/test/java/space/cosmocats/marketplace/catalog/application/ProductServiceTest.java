package space.cosmocats.marketplace.catalog.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import space.cosmocats.marketplace.catalog.domain.Product;
import space.cosmocats.marketplace.catalog.domain.ProductDraft;
import space.cosmocats.marketplace.catalog.domain.ProductRepository;
import space.cosmocats.marketplace.shared.domain.Money;
import space.cosmocats.marketplace.shared.domain.ResourceNotFoundException;
import space.cosmocats.marketplace.shared.paging.Page;
import space.cosmocats.marketplace.shared.paging.PageSpec;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    private static final UUID ID = UUID.fromString("a3e1c7d2-4b5f-4e8a-9c0d-1e2f3a4b5c01");
    private static final UUID CATEGORY = UUID.randomUUID();
    private static final ProductDraft DRAFT =
            new ProductDraft("Star Bowl", "Bowl with stars on it", Money.of("9.99", "USD"), CATEGORY, 5, "a@b.space");

    @Mock
    private ProductRepository repository;

    @InjectMocks
    private ProductService service;

    @Test
    void listReturnsThePageFromTheRepository() {
        PageSpec spec = new PageSpec(0, 10);
        Page<Product> page = new Page<>(List.of(Product.from(ID, DRAFT)), spec, 1);
        when(repository.findPage(spec)).thenReturn(page);

        assertThat(service.list(spec)).isSameAs(page);
    }

    @Test
    void getUnknownIdThrowsNotFound() {
        when(repository.findById(ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(ID))
                .isInstanceOfSatisfying(ResourceNotFoundException.class, e -> {
                    assertThat(e.resource()).isEqualTo("Product");
                    assertThat(e.id()).isEqualTo(ID);
                });
    }

    @Test
    void createUsesIdFromRepositoryAndSaves() {
        when(repository.nextId()).thenReturn(ID);

        Product created = service.create(DRAFT);

        assertThat(created).isEqualTo(Product.from(ID, DRAFT));
        verify(repository).save(created);
    }

    @Test
    void replaceSavesProductWithIdFromRequest() {
        when(repository.existsById(ID)).thenReturn(true);

        Product replaced = service.replace(ID, DRAFT);

        assertThat(replaced.id()).isEqualTo(ID);
        verify(repository).save(replaced);
    }

    @Test
    void deleteRemovesProduct() {
        when(repository.deleteById(ID)).thenReturn(true);

        service.delete(ID);

        verify(repository).deleteById(ID);
    }
}
