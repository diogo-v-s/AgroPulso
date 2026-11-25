package com.agropulso;

import com.agropulso.domain.entity.ClimateReading;
import com.agropulso.domain.entity.Plot;
import com.agropulso.domain.entity.Property;
import com.agropulso.domain.entity.User;
import com.agropulso.domain.enums.ClimateSource;
import com.agropulso.domain.enums.Role;
import com.agropulso.domain.repository.ClimateReadingRepository;
import com.agropulso.domain.repository.CropRepository;
import com.agropulso.domain.repository.PlotRepository;
import com.agropulso.domain.repository.PropertyRepository;
import com.agropulso.domain.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Filtro por propriedade no dashboard e serie diaria de chuva, com isolamento multi-tenant. */
@SpringBootTest
@AutoConfigureMockMvc
class DashboardFilterIT extends AbstractPostgresIT {

    @Autowired MockMvc mockMvc;
    @Autowired UserRepository userRepository;
    @Autowired PropertyRepository propertyRepository;
    @Autowired PlotRepository plotRepository;
    @Autowired CropRepository cropRepository;
    @Autowired ClimateReadingRepository readingRepository;
    @Autowired PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private UUID propertyA;
    private UUID plotA;
    private UUID plotFromOtherUser;
    private String token;

    @BeforeEach
    void setUp() throws Exception {
        readingRepository.deleteAll();
        plotRepository.deleteAll();
        propertyRepository.deleteAll();
        userRepository.deleteAll();

        UUID cropId = cropRepository.findAll().get(0).getId();
        User user = saveUser("dono@agropulso.test");
        Property a = propertyRepository.save(Property.builder().ownerId(user.getId()).name("Fazenda A").build());
        Property b = propertyRepository.save(Property.builder().ownerId(user.getId()).name("Fazenda B").build());
        propertyA = a.getId();

        plotA = plotRepository.save(Plot.builder().propertyId(a.getId()).name("Talhao A1").cropId(cropId)
                .latitude(new BigDecimal("-23.3")).longitude(new BigDecimal("-51.1")).build()).getId();
        plotRepository.save(Plot.builder().propertyId(b.getId()).name("Talhao B1").cropId(cropId).build());

        User other = saveUser("outro@agropulso.test");
        Property otherProperty = propertyRepository.save(Property.builder()
                .ownerId(other.getId()).name("Fazenda do outro").build());
        plotFromOtherUser = plotRepository.save(Plot.builder()
                .propertyId(otherProperty.getId()).name("Talhao secreto").cropId(cropId).build()).getId();

        readingRepository.save(ClimateReading.builder().plotId(plotA).source(ClimateSource.NASA_POWER)
                .readingDate(LocalDate.now()).precipitationMm(new BigDecimal("12.5")).build());

        String login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"dono@agropulso.test\",\"password\":\"senha12345\"}"))
                .andReturn().getResponse().getContentAsString();
        token = objectMapper.readTree(login).get("accessToken").asText();
    }

    private User saveUser(String email) {
        return userRepository.save(User.builder().name("Produtor").email(email)
                .passwordHash(passwordEncoder.encode("senha12345"))
                .role(Role.PRODUTOR).enabled(true).build());
    }

    @Test
    void dashboardSemFiltroTrazPropriedadesDoUsuario() throws Exception {
        mockMvc.perform(get("/api/dashboard").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProperties").value(2))
                .andExpect(jsonPath("$.totalPlots").value(2))
                .andExpect(jsonPath("$.plots", hasSize(2)));
    }

    @Test
    void filtroPorPropriedadeReduzKpisEMapa() throws Exception {
        mockMvc.perform(get("/api/dashboard").param("propertyId", propertyA.toString())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalProperties").value(1))
                .andExpect(jsonPath("$.totalPlots").value(1))
                .andExpect(jsonPath("$.plots", hasSize(1)))
                .andExpect(jsonPath("$.plots[0].name").value("Talhao A1"))
                .andExpect(jsonPath("$.plots[0].propertyName").value("Fazenda A"));
    }

    @Test
    void filtroComPropriedadeDeOutroUsuarioRetorna404() throws Exception {
        UUID inaccessible = propertyRepository.findByOwnerId(
                userRepository.findByEmail("outro@agropulso.test").orElseThrow().getId()).get(0).getId();

        mockMvc.perform(get("/api/dashboard").param("propertyId", inaccessible.toString())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void serieDiariaDeChuvaTem14DiasELeituraDoDia() throws Exception {
        mockMvc.perform(get("/api/plots/{id}/rain-series", plotA).param("days", "14")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plotName").value("Talhao A1"))
                .andExpect(jsonPath("$.days", hasSize(14)))
                .andExpect(jsonPath("$.days[13].date").value(LocalDate.now().toString()))
                .andExpect(jsonPath("$.days[13].rainMm").value(12.5))
                .andExpect(jsonPath("$.days[0].rainMm").doesNotExist());
    }

    @Test
    void serieEIndicadoresDeOutroUsuarioRetornam404() throws Exception {
        mockMvc.perform(get("/api/plots/{id}/rain-series", plotFromOtherUser)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/plots/{id}/indicators", plotFromOtherUser)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }
}
