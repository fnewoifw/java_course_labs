package space.cosmocats.marketplace.shared.config;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import space.cosmocats.marketplace.catalog.api.ProductController;
import space.cosmocats.marketplace.catalog.api.ProductMapperImpl;
import space.cosmocats.marketplace.catalog.application.ProductService;
import space.cosmocats.marketplace.catalog.application.pricing.PriceQuoteService;
import space.cosmocats.marketplace.catalog.domain.Product;
import space.cosmocats.marketplace.shared.domain.Money;
import space.cosmocats.marketplace.shared.paging.Page;
import space.cosmocats.marketplace.shared.paging.PageSpec;

/** With the no-auth profile the API answers without any token or login. */
@WebMvcTest(ProductController.class)
@ActiveProfiles(NoAuthSecurityConfig.PROFILE)
@Import({NoAuthSecurityConfig.class, ProductMapperImpl.class})
class NoAuthProfileTest {

    private static final Product PRODUCT = new Product(UUID.randomUUID(), "Comet Yarn", "Glows in the dark",
            Money.of("5.00", "USD"), UUID.randomUUID(), 3, "shop@comet.space");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private PriceQuoteService priceQuoteService;

    @Test
    void readsWithoutToken() throws Exception {
        when(productService.list(any())).thenReturn(new Page<>(List.of(PRODUCT), new PageSpec(0, 20), 1));

        mvc.perform(get("/api/products"))
                .andExpect(status().isOk());
    }

    @Test
    void writesWithoutToken() throws Exception {
        when(productService.create(any())).thenReturn(PRODUCT);

        mvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content("""
                        {"name": "Comet Yarn", "description": "Glows in the dark",
                         "price": {"amount": 5, "currency": "USD"},
                         "categoryId": "6f1c2b8e-0d1a-4c4e-9a43-1f7f3f5b2a01", "stock": 3,
                         "sellerEmail": "shop@comet.space"}
                        """))
                .andExpect(status().isCreated());
    }
}
