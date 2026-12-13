package space.cosmocats.marketplace.ordering.application.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SalesReportServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-06T15:30:00Z"), ZoneOffset.UTC);
    private static final List<PopularProduct> ROWS =
            List.of(new PopularProduct(UUID.randomUUID(), "Cosmic Milk", 12, 4));

    @Mock
    private SalesStatistics statistics;

    private SalesReportService service;

    @BeforeEach
    void setUp() {
        service = new SalesReportService(statistics, CLOCK);
    }

    @Test
    void countsFromTheStartOfTheGivenDay() {
        when(statistics.popularProducts(Instant.parse("2026-11-01T00:00:00Z"), 5)).thenReturn(ROWS);

        assertThat(service.popularProducts(LocalDate.of(2026, 11, 1), 5)).isEqualTo(ROWS);
    }
}
