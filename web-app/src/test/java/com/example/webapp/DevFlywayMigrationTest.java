package com.example.webapp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.customer.service.CustomerService;
import com.example.webapp.controller.CustomerController;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class DevFlywayMigrationTest {

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private ClientRegistrationRepository clientRegistrationRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @LocalServerPort
    private int port;

    @Test
    void servesAngularUiAndAssetsWithoutApiAuthentication() throws Exception {
        HttpClient client = HttpClient.newHttpClient();
        String baseUrl = "http://localhost:" + port;
        HttpResponse<String> page = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/")).GET().build(),
                HttpResponse.BodyHandlers.ofString()
        );

        assertThat(page.statusCode()).isEqualTo(200);
        assertThat(page.body()).contains("<title>Customer Directory</title>");

        Matcher scriptPath = Pattern.compile("src=\"(main-[^\"]+\\.js)\"")
                .matcher(page.body());
        assertThat(scriptPath.find()).isTrue();
        HttpResponse<String> script = client.send(
                HttpRequest.newBuilder(URI.create(baseUrl + "/" + scriptPath.group(1)))
                        .GET()
                        .build(),
                HttpResponse.BodyHandlers.ofString()
        );
        assertThat(script.statusCode()).isEqualTo(200);
    }

    @Test
    void bindsNamedRequestArguments() throws Exception {
        MockMvc mockMvc = MockMvcBuilders
                .standaloneSetup(new CustomerController(new CustomerService(jdbcTemplate)))
                .build();

        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Alice Example"))
                .andExpect(jsonPath("$[0].email").value("alice@example.com"));

        mockMvc.perform(get("/api/customers/{id}", 42L))
                .andExpect(status().isOk())
                .andExpect(content().string("Customer ID: 42"));

        mockMvc.perform(post("/api/customers/validate")
                        .param("email", "alice@example.com"))
                .andExpect(status().isOk())
                .andExpect(content().string("true"));
    }

    @Test
    void seedsDevCustomers() {
        Long rowCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM customers",
                Long.class
        );

        assertThat(rowCount).isEqualTo(3L);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT email FROM customers WHERE id = 1",
                String.class
        )).isEqualTo("alice@example.com");
    }
}
