package space.cosmocats.marketplace.shared.paging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PagingTest {

    @Test
    void offsetIsPageNumberTimesSize() {
        assertThat(new PageSpec(0, 20).offset()).isZero();
        assertThat(new PageSpec(3, 20).offset()).isEqualTo(60);
    }

    @Test
    void offsetDoesNotOverflowForLargePages() {
        assertThat(new PageSpec(Integer.MAX_VALUE, 100).offset()).isEqualTo(214_748_364_700L);
    }

    @ParameterizedTest
    @CsvSource({"-1, 10, page", "0, 0, size", "0, 101, size", "0, -5, size"})
    void rejectsValuesOutsideTheAllowedRange(int number, int size, String parameter) {
        assertThatThrownBy(() -> new PageSpec(number, size))
                .isInstanceOfSatisfying(InvalidPageSpecException.class,
                        e -> assertThat(e.parameter()).isEqualTo(parameter));
    }

    @ParameterizedTest
    @CsvSource({"0, 0", "1, 1", "10, 1", "11, 2", "20, 2"})
    void totalPagesIsRoundedUp(long totalItems, int expectedPages) {
        assertThat(new Page<>(List.of(), new PageSpec(0, 10), totalItems).totalPages()).isEqualTo(expectedPages);
    }

    @Test
    void itemsAreCopied() {
        List<Integer> source = new ArrayList<>(List.of(1));
        Page<Integer> page = new Page<>(source, new PageSpec(0, 10), 1);

        source.add(2);

        assertThat(page.items()).containsExactly(1);
    }
}
