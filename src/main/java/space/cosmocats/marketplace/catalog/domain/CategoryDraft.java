package space.cosmocats.marketplace.catalog.domain;

import java.util.UUID;

/** What a client may set on a category; becomes a {@link Category} once an id is assigned. */
public record CategoryDraft(String name, String description, UUID parentId) {
}
