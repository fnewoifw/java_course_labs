package space.cosmocats.marketplace.catalog.api;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import space.cosmocats.marketplace.catalog.application.ProductService;
import space.cosmocats.marketplace.catalog.application.pricing.PriceQuote;
import space.cosmocats.marketplace.catalog.application.pricing.PriceQuoteService;
import space.cosmocats.marketplace.catalog.domain.Product;
import space.cosmocats.marketplace.catalog.domain.ProductDraft;
import space.cosmocats.marketplace.shared.config.SecurityConfig;
import space.cosmocats.marketplace.shared.domain.BusinessRule;
import space.cosmocats.marketplace.shared.domain.BusinessRuleViolationException;
import space.cosmocats.marketplace.shared.domain.Money;
import space.cosmocats.marketplace.shared.domain.ResourceNotFoundException;
import space.cosmocats.marketplace.shared.integration.ExternalServiceException;
import space.cosmocats.marketplace.shared.paging.Page;
import space.cosmocats.marketplace.shared.paging.PageSpec;

@WebMvcTest(ProductController.class)
@Import({ProductMapperImpl.class, SecurityConfig.class})
@WithMockUser(roles = "ADMIN")
class ProductControllerTest {

    private static final String PRODUCTS = "/api/products";
    private static final UUID ID = UUID.fromString("a3e1c7d2-4b5f-4e8a-9c0d-1e2f3a4b5c01");
    private static final UUID CATEGORY = UUID.fromString("6f1c2b8e-0d1a-4c4e-9a43-1f7f3f5b2a01");
    private static final String ERRORS = "https://cosmo-cats.market/errors/";
    private static final Product PRODUCT = new Product(ID, "Antigravity Yarn Ball",
            "A yarn ball that floats in zero gravity", Money.of("19.99", "USD"), CATEGORY, 100, "orders@orbit-toys.space");

    private static final String VALID_BODY = """
            {
              "name": "Nebula Scratcher",
              "description": "Scratching post shaped like a nebula",
              "price": {"amount": 25, "currency": "EUR"},
              "categoryId": "6f1c2b8e-0d1a-4c4e-9a43-1f7f3f5b2a01",
              "stock": 5,
              "sellerEmail": "cats@nebula.space"
            }
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ProductService productService;

    @MockitoBean
    private PriceQuoteService priceQuoteService;

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    @Nested
    class ValidRequests {

        @Test
        void listReturnsPagedEnvelope() throws Exception {
            when(productService.list(new PageSpec(1, 2))).thenReturn(new Page<>(List.of(PRODUCT), new PageSpec(1, 2), 3));

            mvc.perform(get(PRODUCTS).param("page", "1").param("size", "2"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(1)))
                    .andExpect(jsonPath("$.content[0].price.amount").value(19.99))
                    .andExpect(jsonPath("$.page").value(1))
                    .andExpect(jsonPath("$.size").value(2))
                    .andExpect(jsonPath("$.totalElements").value(3))
                    .andExpect(jsonPath("$.totalPages").value(2));
        }

        @Test
        void listUsesDefaultPaging() throws Exception {
            when(productService.list(new PageSpec(0, 20))).thenReturn(new Page<>(List.of(), new PageSpec(0, 20), 0));

            mvc.perform(get(PRODUCTS)).andExpect(status().isOk()).andExpect(jsonPath("$.size").value(20));
        }

        @Test
        void getReturnsProduct() throws Exception {
            when(productService.get(ID)).thenReturn(PRODUCT);

            mvc.perform(get(PRODUCTS + "/" + ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(ID.toString()))
                    .andExpect(jsonPath("$.price.currency").value("USD"))
                    .andExpect(jsonPath("$.sellerEmail").value("orders@orbit-toys.space"));
        }

        @Test
        void createReturns201WithLocation() throws Exception {
            when(productService.create(any())).thenAnswer(call -> Product.from(ID, call.getArgument(0)));

            mvc.perform(json(post(PRODUCTS), VALID_BODY))
                    .andExpect(status().isCreated())
                    .andExpect(header().string("Location", endsWith(PRODUCTS + "/" + ID)))
                    .andExpect(jsonPath("$.name").value("Nebula Scratcher"))
                    .andExpect(jsonPath("$.price.amount").value(25.00));

            verify(productService).create(new ProductDraft("Nebula Scratcher", "Scratching post shaped like a nebula",
                    Money.of("25", "EUR"), CATEGORY, 5, "cats@nebula.space"));
        }

        @Test
        void replaceReturnsUpdatedProduct() throws Exception {
            when(productService.replace(eq(ID), any())).thenAnswer(call -> Product.from(ID, call.getArgument(1)));

            mvc.perform(json(put(PRODUCTS + "/" + ID), VALID_BODY))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(ID.toString()));
        }

        @Test
        void deleteReturns204() throws Exception {
            mvc.perform(delete(PRODUCTS + "/" + ID)).andExpect(status().isNoContent()).andExpect(content().string(""));

            verify(productService).delete(ID);
        }

        @Test
        void priceReturnsConvertedQuote() throws Exception {
            when(priceQuoteService.quote(ID, Currency.getInstance("EUR"))).thenReturn(new PriceQuote(ID,
                    Money.of("19.99", "USD"), Money.of("18.46", "EUR"), new BigDecimal("0.9234"), LocalDate.of(2026, 12, 4)));

            mvc.perform(get(PRODUCTS + "/" + ID + "/price").param("currency", "EUR"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.converted.amount").value(18.46))
                    .andExpect(jsonPath("$.converted.currency").value("EUR"))
                    .andExpect(jsonPath("$.rateDate").value("2026-12-04"));
        }
    }

    @Nested
    class InvalidBody {

        static Stream<Arguments> invalidFields() {
            return Stream.of(
                    Arguments.of("\"name\": \"Nebula Scratcher\"", "\"name\": \"   \"", "/name", "is required"),
                    Arguments.of("\"name\": \"Nebula Scratcher\"", "\"name\": \"Plain Scratcher\"", "/name",
                            "must mention something cosmic (star, galaxy, comet...)"),
                    Arguments.of("\"description\": \"Scratching post shaped like a nebula\"", "\"description\": \"short\"",
                            "/description", "must be 10 to 1000 characters long"),
                    Arguments.of("\"price\": {\"amount\": 25, \"currency\": \"EUR\"}", "\"price\": null", "/price", "is required"),
                    Arguments.of("\"amount\": 25", "\"amount\": 0", "/price/amount", "must be greater than 0"),
                    Arguments.of("\"amount\": 25", "\"amount\": 1.999", "/price/amount",
                            "must have at most 10 integer and 2 fraction digits"),
                    Arguments.of("\"currency\": \"EUR\"", "\"currency\": \"XYZ\"", "/price/currency",
                            "must be an ISO 4217 currency code (e.g. USD, EUR, UAH)"),
                    Arguments.of("\"categoryId\": \"6f1c2b8e-0d1a-4c4e-9a43-1f7f3f5b2a01\"", "\"categoryId\": null",
                            "/categoryId", "is required"),
                    Arguments.of("\"stock\": 5", "\"stock\": -1", "/stock", "must not be negative"),
                    Arguments.of("\"sellerEmail\": \"cats@nebula.space\"", "\"sellerEmail\": \"not-an-email\"",
                            "/sellerEmail", "must be a valid email address"),
                    Arguments.of("\"sellerEmail\": \"cats@nebula.space\"", "\"sellerEmail\": \"\"",
                            "/sellerEmail", "is required"));
        }

        @ParameterizedTest(name = "{2} {3}")
        @MethodSource("invalidFields")
        void reportsTheInvalidFieldAsJsonPointer(String validPart, String invalidPart, String pointer, String detail)
                throws Exception {
            String body = VALID_BODY.replace(validPart, invalidPart);

            mvc.perform(json(post(PRODUCTS), body))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.type").value(ERRORS + "validation"))
                    .andExpect(jsonPath("$.title").value("Validation failed"))
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.instance").value(PRODUCTS))
                    .andExpect(jsonPath("$.errors", hasSize(1)))
                    .andExpect(jsonPath("$.errors[0].pointer").value(pointer))
                    .andExpect(jsonPath("$.errors[0].detail").value(detail));

            verifyNoInteractions(productService);
        }

        @Test
        void listsEveryInvalidFieldSortedByName() throws Exception {
            String body = """
                    {"name": "Box", "description": "short", "price": {"amount": -1, "currency": "EUR"},
                     "categoryId": "6f1c2b8e-0d1a-4c4e-9a43-1f7f3f5b2a01", "stock": 5, "sellerEmail": "a@b.space"}
                    """;

            mvc.perform(json(post(PRODUCTS), body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[*].pointer").value(
                            org.hamcrest.Matchers.contains("/description", "/name", "/price/amount")))
                    .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.startsWith("Field 'description'")));
        }

        @Test
        void putIsValidatedTheSameWay() throws Exception {
            mvc.perform(json(put(PRODUCTS + "/" + ID), VALID_BODY.replace("\"stock\": 5", "\"stock\": -1")))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].pointer").value("/stock"));

            verifyNoInteractions(productService);
        }
    }

    @Nested
    class InvalidParameters {

        @ParameterizedTest(name = "page={0} size={1}")
        @MethodSource
        void pagingOutOfRange(String page, String size, String parameter, String detail) throws Exception {
            mvc.perform(get(PRODUCTS).param("page", page).param("size", size))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.type").value(ERRORS + "validation"))
                    .andExpect(jsonPath("$.errors[0].parameter").value(parameter))
                    .andExpect(jsonPath("$.errors[0].detail").value(detail));

            verifyNoInteractions(productService);
        }

        static Stream<Arguments> pagingOutOfRange() {
            return Stream.of(
                    Arguments.of("-1", "10", "page", "must not be negative"),
                    Arguments.of("0", "0", "size", "must be between 1 and 100"),
                    Arguments.of("0", "101", "size", "must be between 1 and 100"),
                    Arguments.of("0", "abc", "size", "has an invalid value"));
        }

        @Test
        void idMustBeUuid() throws Exception {
            mvc.perform(get(PRODUCTS + "/not-a-uuid"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("Parameter 'id' must be a valid UUID."))
                    .andExpect(jsonPath("$.errors[0].parameter").value("id"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"XYZ", "eur", " "})
        void currencyMustBeIsoCode(String currency) throws Exception {
            mvc.perform(get(PRODUCTS + "/" + ID + "/price").param("currency", currency))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.errors[0].parameter").value("currency"));

            verifyNoInteractions(priceQuoteService);
        }
    }

    @Nested
    class ErrorMapping {

        @Test
        void unknownProductIs404() throws Exception {
            when(productService.get(ID)).thenThrow(new ResourceNotFoundException("Product", ID));

            mvc.perform(get(PRODUCTS + "/" + ID))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.type").value(ERRORS + "not-found"))
                    .andExpect(jsonPath("$.title").value("Product not found"))
                    .andExpect(jsonPath("$.instance").value(PRODUCTS + "/" + ID));
        }

        @Test
        void deleteUnknownProductIs404() throws Exception {
            doThrow(new ResourceNotFoundException("Product", ID)).when(productService).delete(ID);

            mvc.perform(delete(PRODUCTS + "/" + ID)).andExpect(status().isNotFound());
        }

        @Test
        void brokenBusinessRuleIs422WithRuleCode() throws Exception {
            when(productService.create(any())).thenThrow(
                    new BusinessRuleViolationException(BusinessRule.AMOUNT_FITS_CURRENCY, "JPY allows at most 0 decimal places."));

            mvc.perform(json(post(PRODUCTS), VALID_BODY))
                    .andExpect(status().isUnprocessableContent())
                    .andExpect(jsonPath("$.type").value(ERRORS + "business-rule"))
                    .andExpect(jsonPath("$.rule").value("amount-fits-currency"));
        }

        @Test
        void failingExchangeRateProviderIs502() throws Exception {
            when(priceQuoteService.quote(any(), any()))
                    .thenThrow(new ExternalServiceException("exchange-rates", "Provider answered with HTTP 503"));

            mvc.perform(get(PRODUCTS + "/" + ID + "/price").param("currency", "EUR"))
                    .andExpect(status().isBadGateway())
                    .andExpect(jsonPath("$.type").value(ERRORS + "external-service"))
                    .andExpect(jsonPath("$.service").value("exchange-rates"))
                    .andExpect(jsonPath("$.detail").value(
                            "A service we depend on did not answer properly. Please try again later."));
        }
    }
}
