package com.agropulso;

import com.agropulso.domain.entity.Plot;
import com.agropulso.domain.entity.Property;
import com.agropulso.domain.entity.User;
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
import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Endpoint de janelas de pulverizacao com seguranca e limites expostos. */
@SpringBootTest
@AutoConfigureMockMvc
class SprayWindowIT extends AbstractPostgresIT {

    @Autowired MockMvc mockMvc;
    @Autowired UserRepository userRepository;
    @Autowired PropertyRepository propertyRepository;
    @Autowired PlotRepository plotRepository;
    @Autowired CropRepository cropRepository;
    @Autowired ClimateReadingRepository readingRepository;
    @Autowired PasswordEncoder passwordEncoder;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private UUID plotId;
    private UUID plotFromOtherUser;
    private String token;

    @BeforeEach
    void setUp() throws Exception {
        readingRepository.deleteAll();
        plotRepository.deleteAll();
        propertyRepository.deleteAll();
        userRepository.deleteAll();

        UUID cropId = cropRepository.findAll().get(0).getId();
        User user = saveUser("spray@agropulso.test");
        Property property = propertyRepository.save(Property.builder().ownerId(user.getId()).name("Fazenda").build());
        plotId = plotRepository.save(Plot.builder().propertyId(property.getId()).name("Talhao A")
                .cropId(cropId).latitude(new BigDecimal("-23.3")).longitude(new BigDecimal("-51.1")).build()).getId();

        User other = saveUser("outro-spray@agropulso.test");
        Property otherProperty = propertyRepository.save(Property.builder().ownerId(other.getId()).name("Outra").build());
        plotFromOtherUser = plotRepository.save(Plot.builder().propertyId(otherProperty.getId())
                .name("Talhao secreto").cropId(cropId).build()).getId();

        String login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"spray@agropulso.test\",\"password\":\"senha12345\"}"))
                .andReturn().getResponse().getContentAsString();
        token = objectMapper.readTree(login).get("accessToken").asText();
    }

    private User saveUser(String email) {
        return userRepository.save(User.builder().name("Produtor").email(email)
                .passwordHash(passwordEncoder.encode("senha12345"))
                .role(Role.PRODUTOR).enabled(true).build());
    }

    @Test
    void janelasSaoClassificadasComLimitesEFlagDeDemo() throws Exception {
        mockMvc.perform(get("/api/plots/{id}/spray-windows", plotId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.plotName").value("Talhao A"))
                .andExpect(jsonPath("$.source").value("MOCK_FORECAST"))
                .andExpect(jsonPath("$.demo").value(true))
                .andExpect(jsonPath("$.thresholds.windMaxMs").value(5))
                .andExpect(jsonPath("$.windows", hasSize(7)))
                .andExpect(jsonPath("$.windows[0].classification").value(
                        org.hamcrest.Matchers.oneOf("IDEAL", "ATTENTION", "UNFAVORABLE")));
    }

    @Test
    void talhaoDeOutroUsuarioRetorna404() throws Exception {
        mockMvc.perform(get("/api/plots/{id}/spray-windows", plotFromOtherUser)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }
}
