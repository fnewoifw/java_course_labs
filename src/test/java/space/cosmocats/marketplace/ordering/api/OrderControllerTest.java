package space.cosmocats.marketplace.ordering.api;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import space.cosmocats.marketplace.ordering.application.OrderService;
import space.cosmocats.marketplace.ordering.domain.Order;
import space.cosmocats.marketplace.ordering.domain.OrderLine;
import space.cosmocats.marketplace.ordering.domain.OrderStatus;
import space.cosmocats.marketplace.shared.config.SecurityConfig;
import space.cosmocats.marketplace.shared.domain.BusinessRule;
import space.cosmocats.marketplace.shared.domain.BusinessRuleViolationException;
import space.cosmocats.marketplace.shared.domain.Money;
import space.cosmocats.marketplace.shared.domain.ResourceNotFoundException;
import space.cosmocats.marketplace.shared.paging.Page;
import space.cosmocats.marketplace.shared.paging.PageSpec;

@WebMvcTest(OrderController.class)
@Import({OrderMapperImpl.class, SecurityConfig.class})
@WithMockUser(roles = "ADMIN")
class OrderControllerTest {

    private static final String ORDERS = "/api/orders";
    private static final UUID CUSTOMER = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID YARN = UUID.fromString("a3e1c7d2-4b5f-4e8a-9c0d-1e2f3a4b5c01");
    private static final Order ORDER = Order.restore("CC-000001", CUSTOMER,
            List.of(new OrderLine(YARN, "Antigravity Yarn Ball", Money.of("19.99", "USD"), 2)),
            Instant.parse("2026-12-06T12:00:00Z"), OrderStatus.NEW);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private OrderService orderService;

    @Test
    void placeReturns201WithOrderNumberInLocation() throws Exception {
        when(orderService.place(CUSTOMER, List.of(new OrderService.Item(YARN, 2)))).thenReturn(ORDER);

        mvc.perform(post(ORDERS).contentType(MediaType.APPLICATION_JSON).content("""
                        {"customerId": "11111111-1111-1111-1111-111111111111",
                         "items": [{"productId": "a3e1c7d2-4b5f-4e8a-9c0d-1e2f3a4b5c01", "quantity": 2}]}
                        """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith(ORDERS + "/CC-000001")))
                .andExpect(jsonPath("$.number").value("CC-000001"))
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.total.amount").value(39.98))
                .andExpect(jsonPath("$.lines[0].unitPrice.currency").value("USD"))
                .andExpect(jsonPath("$.lines[0].quantity").value(2));
    }

    @Test
    void listAndGet() throws Exception {
        when(orderService.list(new PageSpec(0, 20))).thenReturn(new Page<>(List.of(ORDER), new PageSpec(0, 20), 1));
        when(orderService.get("CC-000001")).thenReturn(ORDER);

        mvc.perform(get(ORDERS)).andExpect(status().isOk()).andExpect(jsonPath("$.content", hasSize(1)));
        mvc.perform(get(ORDERS + "/CC-000001")).andExpect(status().isOk()).andExpect(jsonPath("$.customerId").value(CUSTOMER.toString()));
    }

    @Test
    void changeStatus() throws Exception {
        when(orderService.changeStatus("CC-000001", OrderStatus.PAID)).thenReturn(ORDER);

        mvc.perform(put(ORDERS + "/CC-000001/status").contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"PAID\"}"))
                .andExpect(status().isOk());

        verify(orderService).changeStatus("CC-000001", OrderStatus.PAID);
    }

    @Test
    void deleteReturns204() throws Exception {
        mvc.perform(delete(ORDERS + "/CC-000001")).andExpect(status().isNoContent());

        verify(orderService).delete("CC-000001");
    }

    static Stream<Arguments> invalidOrders() {
        return Stream.of(
                Arguments.of("{\"items\": [{\"productId\": \"" + YARN + "\", \"quantity\": 1}]}", "/customerId", "is required"),
                Arguments.of("{\"customerId\": \"" + CUSTOMER + "\", \"items\": []}", "/items", "must contain at least one item"),
                Arguments.of("{\"customerId\": \"" + CUSTOMER + "\"}", "/items", "must contain at least one item"),
                Arguments.of("{\"customerId\": \"" + CUSTOMER + "\", \"items\": [{\"quantity\": 1}]}",
                        "/items/0/productId", "is required"),
                Arguments.of("{\"customerId\": \"" + CUSTOMER + "\", \"items\": [{\"productId\": \"" + YARN + "\", \"quantity\": 0}]}",
                        "/items/0/quantity", "must be between 1 and 1000"),
                Arguments.of("{\"customerId\": \"" + CUSTOMER + "\", \"items\": [{\"productId\": \"" + YARN + "\", \"quantity\": 1001}]}",
                        "/items/0/quantity", "must be between 1 and 1000"));
    }

    @ParameterizedTest(name = "{1} {2}")
    @MethodSource("invalidOrders")
    void invalidOrderIsBadRequest(String body, String pointer, String detail) throws Exception {
        mvc.perform(post(ORDERS).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].pointer").value(pointer))
                .andExpect(jsonPath("$.errors[0].detail").value(detail));

        verifyNoInteractions(orderService);
    }

    @Test
    void unknownOrderIs404() throws Exception {
        when(orderService.get("CC-404404")).thenThrow(new ResourceNotFoundException("Order", "CC-404404"));

        mvc.perform(get(ORDERS + "/CC-404404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Order 'CC-404404' does not exist."));
    }

    @Test
    void notEnoughStockIs422() throws Exception {
        when(orderService.place(eq(CUSTOMER), any())).thenThrow(
                new BusinessRuleViolationException(BusinessRule.STOCK_SUFFICIENT, "Only 1 left."));

        mvc.perform(post(ORDERS).contentType(MediaType.APPLICATION_JSON).content(
                        "{\"customerId\": \"" + CUSTOMER + "\", \"items\": [{\"productId\": \"" + YARN + "\", \"quantity\": 5}]}"))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.rule").value("stock-sufficient"));
    }
}
