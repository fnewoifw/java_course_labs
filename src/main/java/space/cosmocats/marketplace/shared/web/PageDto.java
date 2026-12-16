package space.cosmocats.marketplace.shared.web;

import java.util.List;
import java.util.function.Function;
import space.cosmocats.marketplace.shared.paging.Page;

/** Paged envelope returned by list endpoints. */
public record PageDto<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    public static <S, T> PageDto<T> of(Page<S> page, Function<? super S, ? extends T> toDto) {
        Page<T> mapped = page.map(toDto);
        return new PageDto<>(mapped.items(), mapped.spec().number(), mapped.spec().size(),
                mapped.totalItems(), mapped.totalPages());
    }
}
