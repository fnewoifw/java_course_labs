package space.cosmocats.marketplace.catalog.api;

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

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import space.cosmocats.marketplace.catalog.application.CategoryService;
import space.cosmocats.marketplace.catalog.domain.Category;
import space.cosmocats.marketplace.catalog.domain.CategoryDraft;
import space.cosmocats.marketplace.shared.config.SecurityConfig;
import space.cosmocats.marketplace.shared.domain.ResourceNotFoundException;

@WebMvcTest(CategoryController.class)
@Import({CategoryMapperImpl.class, SecurityConfig.class})
@WithMockUser(roles = "ADMIN")
class CategoryControllerTest {

    private static final String CATEGORIES = "/api/categories";
    private static final UUID TOYS = UUID.fromString("6f1c2b8e-0d1a-4c4e-9a43-1f7f3f5b2a01");
    private static final UUID BALLS = UUID.fromString("11111111-0000-0000-0000-000000000001");
    private static final Category BALLS_CATEGORY = new Category(BALLS, "Balls", "Round toys", TOYS);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CategoryService categoryService;

    @Test
    void listReturnsAllCategories() throws Exception {
        when(categoryService.list()).thenReturn(List.of(new Category(TOYS, "Toys", "Things to play with", null), BALLS_CATEGORY));

        mvc.perform(get(CATEGORIES))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[1].parentId").value(TOYS.toString()));
    }

    @Test
    void getReturnsCategory() throws Exception {
        when(categoryService.get(BALLS)).thenReturn(BALLS_CATEGORY);

        mvc.perform(get(CATEGORIES + "/" + BALLS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Balls"));
    }

    @Test
    void createReturns201() throws Exception {
        when(categoryService.create(new CategoryDraft("Balls", "Round toys", TOYS))).thenReturn(BALLS_CATEGORY);

        mvc.perform(post(CATEGORIES).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Balls\", \"description\": \"Round toys\", \"parentId\": \"" + TOYS + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith(CATEGORIES + "/" + BALLS)))
                .andExpect(jsonPath("$.id").value(BALLS.toString()));
    }

    @Test
    void replaceReturnsUpdatedCategory() throws Exception {
        when(categoryService.replace(eq(BALLS), any())).thenReturn(BALLS_CATEGORY);

        mvc.perform(put(CATEGORIES + "/" + BALLS).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Balls\", \"description\": \"Round toys\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void deleteReturns204() throws Exception {
        mvc.perform(delete(CATEGORIES + "/" + BALLS)).andExpect(status().isNoContent());

        verify(categoryService).delete(BALLS);
    }

    @ParameterizedTest(name = "{2} {3}")
    @CsvSource(delimiter = '|', value = {
            "''         | 'Round toys' | /name        | is required",
            "'Balls'    | ''           | /description | is required"
    })
    void invalidBodyIsBadRequest(String name, String description, String pointer, String detail) throws Exception {
        mvc.perform(post(CATEGORIES).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"" + name + "\", \"description\": \"" + description + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].pointer").value(pointer))
                .andExpect(jsonPath("$.errors[0].detail").value(detail));

        verifyNoInteractions(categoryService);
    }

    @Test
    void unknownCategoryIs404() throws Exception {
        when(categoryService.get(BALLS)).thenThrow(new ResourceNotFoundException("Category", BALLS));

        mvc.perform(get(CATEGORIES + "/" + BALLS))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Category not found"));
    }
}
