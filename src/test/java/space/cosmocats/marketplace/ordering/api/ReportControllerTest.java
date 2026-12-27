package space.cosmocats.marketplace.ordering.api;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import space.cosmocats.marketplace.ordering.application.report.PopularProduct;
import space.cosmocats.marketplace.ordering.application.report.SalesReportService;
import space.cosmocats.marketplace.shared.config.SecurityConfig;

@WebMvcTest(ReportController.class)
@Import({OrderMapperImpl.class, SecurityConfig.class})
@WithMockUser(roles = "ADMIN")
class ReportControllerTest {

    private static final String REPORT = "/api/reports/popular-products";
    private static final UUID MILK = UUID.fromString("b4f2d8e3-5c6a-4f9b-8d1e-2f3a4b5c6d02");

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private SalesReportService reportService;

    @Test
    void returnsReportRows() throws Exception {
        when(reportService.popularProducts(LocalDate.of(2026, 11, 1), 5))
                .thenReturn(List.of(new PopularProduct(MILK, "Cosmic Milk", 12, 4)));

        mvc.perform(get(REPORT).param("since", "2026-11-01").param("limit", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productName").value("Cosmic Milk"))
                .andExpect(jsonPath("$[0].unitsSold").value(12))
                .andExpect(jsonPath("$[0].ordersCount").value(4));
    }

    @Test
    void sinceIsOptionalAndLimitDefaultsTo10() throws Exception {
        when(reportService.popularProducts(null, 10)).thenReturn(List.of());

        mvc.perform(get(REPORT)).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "51", "-3"})
    void limitOutOfRangeIsBadRequest(String limit) throws Exception {
        mvc.perform(get(REPORT).param("limit", limit))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].parameter").value("limit"))
                .andExpect(jsonPath("$.errors[0].detail").value("must be between 1 and 50"));

        verifyNoInteractions(reportService);
    }
}
