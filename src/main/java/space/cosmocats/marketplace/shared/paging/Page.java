package space.cosmocats.marketplace.shared.paging;

import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/** One page of items together with the request that produced it and the total count. */
public record Page<T>(List<T> items, PageSpec spec, long totalItems) {

    public Page {
        items = List.copyOf(Objects.requireNonNull(items, "items"));
        Objects.requireNonNull(spec, "spec");
    }

    public int totalPages() {
        return (int) ((totalItems + spec.size() - 1) / spec.size());
    }

    public <R> Page<R> map(Function<? super T, ? extends R> mapper) {
        return new Page<>(items.stream().<R>map(mapper).toList(), spec, totalItems);
    }
}
