package com.agropulso;

import com.agropulso.domain.entity.ClimateReading;
import com.agropulso.domain.entity.Plot;
import com.agropulso.domain.entity.Property;
import com.agropulso.domain.entity.User;
import com.agropulso.domain.enums.ClimateSource;
import com.agropulso.domain.enums.Role;
import com.agropulso.domain.repository.ClimateReadingRepository;
import com.agropulso.domain.repository.CropRepository;
import com.agropulso.domain.repository.FieldActivityRepository;
import com.agropulso.domain.repository.ManualRainReadingRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Diario de campo ponta a ponta: migration V7, upsert, comparacao e isolamento. */
@SpringBootTest
@AutoConfigureMockMvc
class FieldDiaryIT extends AbstractPostgresIT {

    @Autowired MockMvc mockMvc;
    @Autowired UserRepository userRepository;
    @Autowired PropertyRepository propertyRepository;
    @Autowired PlotRepository plotRepository;
    @Autowired CropRepository cropRepository;
    @Autowired ManualRainReadingRepository manualRepository;
    @Autowired FieldActivityRepository activityRepository;
    @Autowired ClimateReadingRepository readingRepository;
    @Autowired PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private UUID plotId;
    private UUID plotFromOtherUser;
    private String token;

    @BeforeEach
    void setUp() throws Exception {
        readingRepository.deleteAll();
        manualRepository.deleteAll();
        activityRepository.deleteAll();
        plotRepository.deleteAll();
        propertyRepository.deleteAll();
        userRepository.deleteAll();

        UUID cropId = cropRepository.findAll().get(0).getId();
        User user = saveUser("diario@agropulso.test");
        Property property = propertyRepository.save(Property.builder().ownerId(user.getId()).name("Fazenda").build());
        plotId = plotRepository.save(Plot.builder().propertyId(property.getId()).name("Talhao A")
                .cropId(cropId).build()).getId();

        User other = saveUser("outro-diario@agropulso.test");
        Property otherProperty = propertyRepository.save(Property.builder().ownerId(other.getId()).name("Outra").build());
        plotFromOtherUser = plotRepository.save(Plot.builder().propertyId(otherProperty.getId())
                .name("Talhao secreto").cropId(cropId).build()).getId();

        String login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"diario@agropulso.test\",\"password\":\"senha12345\"}"))
                .andReturn().getResponse().getContentAsString();
        token = objectMapper.readTree(login).get("accessToken").asText();
    }

    private User saveUser(String email) {
        return userRepository.save(User.builder().name("Produtor").email(email)
                .passwordHash(passwordEncoder.encode("senha12345"))
                .role(Role.PRODUTOR).enabled(true).build());
    }

    private String rainPayload(double mm) {
        return "{\"date\":\"" + LocalDate.now() + "\",\"rainMm\":" + mm + ",\"note\":\"Leitura local\"}";
    }

    @Test
    void upsertLeituraAtividadeEComparacao() throws Exception {
        mockMvc.perform(post("/api/plots/{id}/field-diary/rain", plotId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(rainPayload(12.5)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rainMm").value(12.5))
                .andExpect(jsonPath("$.recordedBy").exists());

        // Releitura no mesmo dia atualiza (nao duplica)
        mockMvc.perform(post("/api/plots/{id}/field-diary/rain", plotId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(rainPayload(14)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/plots/{id}/field-diary/activities", plotId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"date\":\"" + LocalDate.now() + "\",\"type\":\"ADUBACAO\","
                                + "\"product\":\"Urea\",\"note\":\"Antes da chuva\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("ADUBACAO"));

        readingRepository.save(ClimateReading.builder().plotId(plotId).source(ClimateSource.NASA_POWER)
                .readingDate(LocalDate.now()).precipitationMm(BigDecimal.TEN).build());

        mockMvc.perform(get("/api/plots/{id}/field-diary", plotId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plotName").value("Talhao A"))
                .andExpect(jsonPath("$.readings", hasSize(1)))
                .andExpect(jsonPath("$.readings[0].rainMm").value(14))
                .andExpect(jsonPath("$.comparison[0].automaticMm").value(10))
                .andExpect(jsonPath("$.comparison[0].deltaMm").value(4))
                .andExpect(jsonPath("$.ratio").value(1.4))
                .andExpect(jsonPath("$.activities[0].type").value("ADUBACAO"));
    }

    @Test
    void exclusaoRemoveRegistro() throws Exception {
        String response = mockMvc.perform(post("/api/plots/{id}/field-diary/rain", plotId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(rainPayload(5)))
                .andReturn().getResponse().getContentAsString();
        UUID readingId = UUID.fromString(objectMapper.readTree(response).get("id").asText());

        mockMvc.perform(delete("/api/plots/{id}/field-diary/rain/{readingId}", plotId, readingId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/plots/{id}/field-diary", plotId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.readings", hasSize(0)));
    }

    @Test
    void leituraNegativaRetorna400() throws Exception {
        mockMvc.perform(post("/api/plots/{id}/field-diary/rain", plotId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(rainPayload(-1)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void talhaoDeOutroUsuarioRetorna404() throws Exception {
        mockMvc.perform(get("/api/plots/{id}/field-diary", plotFromOtherUser)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/plots/{id}/field-diary/rain", plotFromOtherUser)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(rainPayload(5)))
                .andExpect(status().isNotFound());
    }
}
