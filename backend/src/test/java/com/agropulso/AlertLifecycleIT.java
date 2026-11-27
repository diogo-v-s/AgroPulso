package com.agropulso;

import com.agropulso.domain.entity.Alert;
import com.agropulso.domain.entity.Plot;
import com.agropulso.domain.entity.Property;
import com.agropulso.domain.entity.User;
import com.agropulso.domain.enums.AlertStatus;
import com.agropulso.domain.enums.AlertType;
import com.agropulso.domain.enums.Role;
import com.agropulso.domain.enums.Severity;
import com.agropulso.domain.repository.AlertRepository;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Ciclo de alertas ponta a ponta: seguranca, PATCH, historico e dashboard. */
@SpringBootTest
@AutoConfigureMockMvc
class AlertLifecycleIT extends AbstractPostgresIT {

    @Autowired MockMvc mockMvc;
    @Autowired UserRepository userRepository;
    @Autowired PropertyRepository propertyRepository;
    @Autowired PlotRepository plotRepository;
    @Autowired CropRepository cropRepository;
    @Autowired AlertRepository alertRepository;
    @Autowired PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private UUID alertId;
    private String token;

    @BeforeEach
    void setUp() throws Exception {
        alertRepository.deleteAll();
        plotRepository.deleteAll();
        propertyRepository.deleteAll();
        userRepository.deleteAll();

        User user = userRepository.save(User.builder().name("Produtor").email("alertas@agropulso.test")
                .passwordHash(passwordEncoder.encode("senha12345"))
                .role(Role.PRODUTOR).enabled(true).build());
        Property property = propertyRepository.save(Property.builder()
                .ownerId(user.getId()).name("Fazenda teste").build());
        Plot plot = plotRepository.save(Plot.builder().propertyId(property.getId()).name("Talhao 1")
                .cropId(cropRepository.findAll().get(0).getId())
                .latitude(new BigDecimal("-23.3")).longitude(new BigDecimal("-51.1"))
                .plantingDate(LocalDate.now().minusDays(30)).build());
        alertId = alertRepository.save(Alert.builder().plotId(plot.getId()).type(AlertType.DRY_SPELL)
                .severity(Severity.WARNING).title("Seca prevista").message("Antecipe a irrigacao")
                .alertDate(LocalDate.now()).status(AlertStatus.OPEN).build()).getId();

        String login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alertas@agropulso.test\",\"password\":\"senha12345\"}"))
                .andReturn().getResponse().getContentAsString();
        token = objectMapper.readTree(login).get("accessToken").asText();
    }

    @Test
    void resolveComObservacaoEListaNoHistorico() throws Exception {
        mockMvc.perform(patch("/api/alerts/{id}/status", alertId)
                        .param("status", "RESOLVED")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resolutionNote\":\"Irrigacao acionada\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"))
                .andExpect(jsonPath("$.resolutionNote").value("Irrigacao acionada"))
                .andExpect(jsonPath("$.resolvedBy").exists())
                .andExpect(jsonPath("$.resolvedAt").exists());

        mockMvc.perform(get("/api/alerts").param("status", "ALL")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("RESOLVED"));
    }

    @Test
    void transicaoInvalidaRetorna400() throws Exception {
        mockMvc.perform(patch("/api/alerts/{id}/status", alertId)
                        .param("status", "RESOLVED")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/alerts/{id}/status", alertId)
                        .param("status", "ACKNOWLEDGED")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("dados enviados sao invalidos")));
    }

    @Test
    void reaberturaLimpaObservacao() throws Exception {
        mockMvc.perform(patch("/api/alerts/{id}/status", alertId)
                        .param("status", "RESOLVED")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"resolutionNote\":\"Vistoria realizada\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/alerts/{id}/status", alertId)
                        .param("status", "OPEN")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.resolutionNote").doesNotExist());
    }

    @Test
    void dashboardTrazCoordenadasENomeDaPropriedade() throws Exception {
        mockMvc.perform(get("/api/dashboard").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plots[0].name").value("Talhao 1"))
                .andExpect(jsonPath("$.plots[0].propertyName").value("Fazenda teste"))
                .andExpect(jsonPath("$.plots[0].latitude").exists())
                .andExpect(jsonPath("$.plots[0].status").value("OK"));
    }
}
