package space.cosmocats.marketplace.shared.security;

import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import space.cosmocats.marketplace.catalog.api.ProductController;
import space.cosmocats.marketplace.catalog.api.ProductMapperImpl;
import space.cosmocats.marketplace.catalog.application.ProductService;
import space.cosmocats.marketplace.catalog.application.pricing.PriceQuoteService;
import space.cosmocats.marketplace.catalog.domain.CategoryRepository;
import space.cosmocats.marketplace.catalog.domain.Product;
import space.cosmocats.marketplace.catalog.domain.ProductRepository;
import space.cosmocats.marketplace.shared.config.MethodSecurityConfig;
import space.cosmocats.marketplace.shared.config.SecurityConfig;
import space.cosmocats.marketplace.shared.domain.Money;
import space.cosmocats.marketplace.shared.paging.Page;
import space.cosmocats.marketplace.shared.paging.PageSpec;
import space.cosmocats.marketplace.support.TestJwts;

/**
 * The API filter chain with real signed tokens: the keys come from a WireMock stub of the
 * OAuth 2.0 server's JWKS endpoint, the same way as with docker compose locally.
 * ProductService is the real one, so its {@code @PreAuthorize} checks run too; only the storage is mocked.
 */
@WebMvcTest(ProductController.class)
@Import({SecurityConfig.class, MethodSecurityConfig.class, ProductMapperImpl.class, ProductService.class})
class ApiSecurityTest {

    private static final String PRODUCTS = "/api/products";
    private static final String ERRORS = "https://cosmo-cats.market/errors/";
    private static final Product PRODUCT = new Product(UUID.randomUUID(), "Comet Yarn", "Glows in the dark",
            Money.of("5.00", "USD"), UUID.randomUUID(), 3, "shop@comet.space");
    private static final String NEW_PRODUCT = """
            {"name": "Comet Yarn", "description": "Glows in the dark", "price": {"amount": 5, "currency": "USD"},
             "categoryId": "6f1c2b8e-0d1a-4c4e-9a43-1f7f3f5b2a01", "stock": 3, "sellerEmail": "shop@comet.space"}
            """;

    @RegisterExtension
    static WireMockExtension authServer = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort()).build();

    @DynamicPropertySource
    static void jwks(DynamicPropertyRegistry registry) {
        registry.add("spring.security.oauth2.resourceserver.jwt.jwk-set-uri",
                () -> authServer.baseUrl() + "/.well-known/jwks.json");
    }

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ProductRepository products;

    @MockitoBean
    private CategoryRepository categories;

    @MockitoBean
    private PriceQuoteService priceQuoteService;

    @BeforeEach
    void setUp() {
        authServer.stubFor(get("/.well-known/jwks.json").willReturn(okJson(TestJwts.jwks())));
        when(products.findPage(any())).thenReturn(new Page<>(List.of(PRODUCT), new PageSpec(0, 20), 1));
        when(products.nextId()).thenReturn(UUID.randomUUID());
        when(categories.existsById(any())).thenReturn(true);
    }

    private static MockHttpServletRequestBuilder withToken(MockHttpServletRequestBuilder request, String token) {
        return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
    }

    private static MockHttpServletRequestBuilder newProduct() {
        return post(PRODUCTS).contentType(MediaType.APPLICATION_JSON).content(NEW_PRODUCT);
    }

    @Test
    void withoutTokenIs401() throws Exception {
        mvc.perform(MockMvcRequestBuilders.get(PRODUCTS))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.type").value(ERRORS + "unauthorized"))
                .andExpect(jsonPath("$.detail").value("A Bearer access token is required."));
    }

    @Test
    void userTokenCanReadTheCatalog() throws Exception {
        mvc.perform(withToken(MockMvcRequestBuilders.get(PRODUCTS), TestJwts.token("cat-1", "USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Comet Yarn"));
    }

    @Test
    void expiredTokenIs401() throws Exception {
        mvc.perform(withToken(MockMvcRequestBuilders.get(PRODUCTS), TestJwts.expiredToken("cat-1", "USER")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("The access token is invalid or expired."));
    }

    @Test
    void userCannotChangeTheCatalog() throws Exception {
        mvc.perform(withToken(newProduct(), TestJwts.token("cat-1", "USER")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.type").value(ERRORS + "forbidden"));

        verify(products, never()).save(any());
    }

    @Test
    void adminCanAddProducts() throws Exception {
        mvc.perform(withToken(newProduct(), TestJwts.token("boss-cat", "ADMIN")))
                .andExpect(status().isCreated());
    }
}
