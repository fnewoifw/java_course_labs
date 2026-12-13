package space.cosmocats.marketplace.catalog.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static space.cosmocats.marketplace.support.RuleAssertions.assertViolates;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import space.cosmocats.marketplace.catalog.domain.Category;
import space.cosmocats.marketplace.catalog.domain.CategoryDraft;
import space.cosmocats.marketplace.catalog.domain.CategoryRepository;
import space.cosmocats.marketplace.shared.domain.BusinessRule;
import space.cosmocats.marketplace.shared.domain.ResourceConflictException;
import space.cosmocats.marketplace.shared.domain.ResourceNotFoundException;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    private static final UUID TOYS = UUID.fromString("6f1c2b8e-0d1a-4c4e-9a43-1f7f3f5b2a01");
    private static final UUID BALLS = UUID.fromString("11111111-0000-0000-0000-000000000001");
    private static final UUID SMALL_BALLS = UUID.fromString("11111111-0000-0000-0000-000000000002");
    private static final Category TOYS_CATEGORY = new Category(TOYS, "Toys", "Things to play with", null);

    @Mock
    private CategoryRepository categories;

    @InjectMocks
    private CategoryService service;

    @Test
    void listAndGet() {
        when(categories.findAll()).thenReturn(List.of(TOYS_CATEGORY));
        when(categories.findById(TOYS)).thenReturn(Optional.of(TOYS_CATEGORY));

        assertThat(service.list()).containsExactly(TOYS_CATEGORY);
        assertThat(service.get(TOYS)).isEqualTo(TOYS_CATEGORY);
    }

    @Test
    void getUnknownIsNotFound() {
        when(categories.findById(TOYS)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(TOYS)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createsTopLevelCategory() {
        when(categories.nextId()).thenReturn(TOYS);

        Category created = service.create(new CategoryDraft("Toys", "Things to play with", null));

        assertThat(created).isEqualTo(TOYS_CATEGORY);
        verify(categories).save(TOYS_CATEGORY);
    }

    @Test
    void createsSubcategoryUnderExistingParent() {
        when(categories.nextId()).thenReturn(BALLS);
        when(categories.findById(TOYS)).thenReturn(Optional.of(TOYS_CATEGORY));

        Category created = service.create(new CategoryDraft("Balls", "Round toys", TOYS));

        assertThat(created.parentId()).isEqualTo(TOYS);
        verify(categories).save(created);
    }

    @Test
    void parentMustExist() {
        when(categories.nextId()).thenReturn(BALLS);
        when(categories.findById(TOYS)).thenReturn(Optional.empty());

        assertViolates(BusinessRule.CATEGORY_PARENT_EXISTS,
                () -> service.create(new CategoryDraft("Balls", "Round toys", TOYS)));
        verify(categories, never()).save(any());
    }

    @Test
    void replaceUpdatesExistingCategory() {
        when(categories.existsById(TOYS)).thenReturn(true);

        Category replaced = service.replace(TOYS, new CategoryDraft("Cat toys", "Toys for cats", null));

        assertThat(replaced.name()).isEqualTo("Cat toys");
        verify(categories).save(replaced);
    }

    @Test
    void deletesUnusedCategory() {
        when(categories.existsById(TOYS)).thenReturn(true);
        when(categories.isInUse(TOYS)).thenReturn(false);

        service.delete(TOYS);

        verify(categories).deleteById(TOYS);
    }

    @Test
    void categoryInUseIsNotDeleted() {
        when(categories.existsById(TOYS)).thenReturn(true);
        when(categories.isInUse(TOYS)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(TOYS)).isInstanceOf(ResourceConflictException.class);
        verify(categories, never()).deleteById(any());
    }
}
