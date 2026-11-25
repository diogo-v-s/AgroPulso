package com.agropulso;

import com.agropulso.domain.entity.Indicator;
import com.agropulso.domain.entity.Plot;
import com.agropulso.domain.entity.Property;
import com.agropulso.domain.entity.User;
import com.agropulso.domain.enums.IndicatorStatus;
import com.agropulso.domain.enums.Role;
import com.agropulso.domain.repository.ClimateReadingRepository;
import com.agropulso.domain.repository.CropRepository;
import com.agropulso.domain.repository.CropStageRepository;
import com.agropulso.domain.repository.IndicatorRepository;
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
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tabela de estagios fenologicos e exposicao do estagio no indicador. */
@SpringBootTest
@AutoConfigureMockMvc
class PhenologyIT extends AbstractPostgresIT {

    private static final UUID SOJA_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Autowired MockMvc mockMvc;
    @Autowired UserRepository userRepository;
    @Autowired PropertyRepository propertyRepository;
    @Autowired PlotRepository plotRepository;
    @Autowired CropRepository cropRepository;
    @Autowired CropStageRepository stageRepository;
    @Autowired IndicatorRepository indicatorRepository;
    @Autowired ClimateReadingRepository readingRepository;
    @Autowired PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private UUID plotId;
    private String token;

    @BeforeEach
    void setUp() throws Exception {
        indicatorRepository.deleteAll();
        readingRepository.deleteAll();
        plotRepository.deleteAll();
        propertyRepository.deleteAll();
        userRepository.deleteAll();

        User user = userRepository.save(User.builder().name("Produtor").email("feno@agropulso.test")
                .passwordHash(passwordEncoder.encode("senha12345"))
                .role(Role.PRODUTOR).enabled(true).build());
        Property property = propertyRepository.save(Property.builder().ownerId(user.getId()).name("Fazenda").build());
        plotId = plotRepository.save(Plot.builder().propertyId(property.getId()).name("Talhao Soja")
                .cropId(SOJA_ID).build()).getId();

        String login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"feno@agropulso.test\",\"password\":\"senha12345\"}"))
                .andReturn().getResponse().getContentAsString();
        token = objectMapper.readTree(login).get("accessToken").asText();
    }

    @Test
    void migrationSeedouCincoEstagiosParaCadaCultura() {
        var stages = stageRepository.findByCropIdOrderBySortOrderAsc(SOJA_ID);

        assertThat(stages).hasSize(5);
        assertThat(stages.get(0).getCode()).isEqualTo("GERMINACAO");
        assertThat(stages.get(2).getCode()).isEqualTo("FLORACAO");
        assertThat(stages.get(2).getGddStart()).isEqualByComparingTo("550");
        assertThat(stageRepository.findByCropIdOrderBySortOrderAsc(UUID.fromString(
                "22222222-2222-2222-2222-222222222222"))).hasSize(5);
    }

    @Test
    void endpointDeEstagiosPorCultura() throws Exception {
        mockMvc.perform(get("/api/crops/{id}/stages", SOJA_ID)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[2].code").value("FLORACAO"))
                .andExpect(jsonPath("$[2].gddStart").value(550));
    }

    @Test
    void indicadorExpõeEstagioEProximo() throws Exception {
        indicatorRepository.save(Indicator.builder().plotId(plotId).calculatedDate(LocalDate.now())
                .status(IndicatorStatus.ATTENTION).calculatedAt(Instant.now())
                .gddAccumulated(new BigDecimal("640"))
                .stageCode("FLORACAO").stageName("Floração")
                .nextStageName("Enchimento de grãos").gddToNextStage(new BigDecimal("110")).build());

        mockMvc.perform(get("/api/plots/{id}/indicators", plotId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].stageCode").value("FLORACAO"))
                .andExpect(jsonPath("$[0].stageName").value("Floração"))
                .andExpect(jsonPath("$[0].nextStageName").value("Enchimento de grãos"))
                .andExpect(jsonPath("$[0].gddToNextStage").value(110));
    }
}
