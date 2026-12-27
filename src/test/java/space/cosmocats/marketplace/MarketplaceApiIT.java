package space.cosmocats.marketplace;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import space.cosmocats.marketplace.support.PostgresContainerConfig;

/**
 * The whole application on a real PostgreSQL: HTTP request -> service transaction -> database and back.
 * Data stays between tests, so every test creates the products it works with.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresContainerConfig.class)
@WithMockUser(roles = "ADMIN")
class MarketplaceApiIT {

    private static final String TOYS = "6f1c2b8e-0d1a-4c4e-9a43-1f7f3f5b2a01";
    private static final String CUSTOMER = "11111111-1111-1111-1111-111111111111";

    @Autowired
    private MockMvc mvc;

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder request, String body) {
        return request.contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private String createProduct(String name, int stock) throws Exception {
        String body = mvc.perform(json(post("/api/products"), """
                        {"name": "%s", "description": "Created by an integration test",
                         "price": {"amount": 10, "currency": "USD"}, "categoryId": "%s",
                         "stock": %d, "sellerEmail": "it@seller.space"}
                        """.formatted(name, TOYS, stock)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private String placeOrder(String productId, int quantity) throws Exception {
        String body = mvc.perform(json(post("/api/orders"), """
                        {"customerId": "%s", "items": [{"productId": "%s", "quantity": %d}]}
                        """.formatted(CUSTOMER, productId, quantity)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.number");
    }

    @Test
    void productCrudIsStoredInTheDatabase() throws Exception {
        String id = createProduct("Rocket Scratcher", 5);

        mvc.perform(get("/api/products/" + id)).andExpect(status().isOk()).andExpect(jsonPath("$.stock").value(5));

        mvc.perform(json(put("/api/products/" + id), """
                        {"name": "Rocket Scratcher XL", "description": "Bigger rocket for big cats",
                         "price": {"amount": 15, "currency": "USD"}, "categoryId": "%s",
                         "stock": 7, "sellerEmail": "it@seller.space"}
                        """.formatted(TOYS)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Rocket Scratcher XL"));

        mvc.perform(delete("/api/products/" + id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/products/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void sameNameInOneCategoryIsConflict() throws Exception {
        createProduct("Galaxy Mouse", 1);

        mvc.perform(json(post("/api/products"), """
                        {"name": "Galaxy Mouse", "description": "Second mouse with the same name",
                         "price": {"amount": 3, "currency": "USD"}, "categoryId": "%s",
                         "stock": 1, "sellerEmail": "other@seller.space"}
                        """.formatted(TOYS)))
                .andExpect(status().isConflict());
    }

    @Test
    void placingAndCancellingAnOrderMovesStock() throws Exception {
        String productId = createProduct("Comet Laser", 10);

        String number = placeOrder(productId, 4);
        mvc.perform(get("/api/products/" + productId)).andExpect(jsonPath("$.stock").value(6));
        mvc.perform(get("/api/orders/" + number))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total.amount").value(40.00));

        mvc.perform(json(put("/api/orders/" + number + "/status"), "{\"status\": \"CANCELLED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(get("/api/products/" + productId)).andExpect(jsonPath("$.stock").value(10));

        mvc.perform(delete("/api/orders/" + number)).andExpect(status().isNoContent());
        mvc.perform(get("/api/orders/" + number)).andExpect(status().isNotFound());
    }

    @Test
    void reportShowsMostBoughtProducts() throws Exception {
        String productId = createProduct("Meteor Treats", 500);
        placeOrder(productId, 300);

        mvc.perform(get("/api/reports/popular-products").param("limit", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].productName").value("Meteor Treats"))
                .andExpect(jsonPath("$[0].unitsSold").value(300));
    }

    @Test
    void categoriesCrud() throws Exception {
        String body = mvc.perform(json(post("/api/categories"), """
                        {"name": "Scratchers", "description": "Things to scratch", "parentId": "%s"}
                        """.formatted(TOYS)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(body, "$.id");

        mvc.perform(get("/api/categories/" + id)).andExpect(jsonPath("$.parentId").value(TOYS));
        mvc.perform(delete("/api/categories/" + TOYS)).andExpect(status().isConflict());
        mvc.perform(delete("/api/categories/" + id)).andExpect(status().isNoContent());
    }
}
