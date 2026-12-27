package space.cosmocats.marketplace.shared.security;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import space.cosmocats.marketplace.catalog.application.ProductService;
import space.cosmocats.marketplace.catalog.domain.CategoryRepository;
import space.cosmocats.marketplace.catalog.domain.ProductRepository;
import space.cosmocats.marketplace.ordering.application.report.SalesReportService;
import space.cosmocats.marketplace.ordering.application.report.SalesStatistics;
import space.cosmocats.marketplace.shared.config.MethodSecurityConfig;

/** {@code @PreAuthorize} on the services: who may read and who may change. */
@SpringJUnitConfig({MethodSecurityConfig.class, ProductService.class, SalesReportService.class})
class MethodSecurityTest {

    private static final UUID ID = UUID.randomUUID();

    @Autowired
    private ProductService productService;

    @Autowired
    private SalesReportService reportService;

    @MockitoBean
    private ProductRepository products;

    @MockitoBean
    private CategoryRepository categories;

    @MockitoBean
    private SalesStatistics statistics;

    @MockitoBean
    private Clock clock;

    @Test
    @WithMockUser(roles = "USER")
    void userCannotDeleteProducts() {
        assertThatThrownBy(() -> productService.delete(ID)).isInstanceOf(AccessDeniedException.class);

        verify(products, never()).deleteById(any());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanDeleteProducts() {
        when(products.deleteById(ID)).thenReturn(true);

        productService.delete(ID);

        verify(products).deleteById(ID);
    }

    @Test
    @WithMockUser(roles = "USER")
    void reportIsOnlyForAdmin() {
        assertThatThrownBy(() -> reportService.popularProducts(LocalDate.of(2026, 12, 1), 10))
                .isInstanceOf(AccessDeniedException.class);
    }
}
