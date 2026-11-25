package com.agropulso;

import com.agropulso.domain.entity.Property;
import com.agropulso.domain.entity.User;
import com.agropulso.domain.enums.Role;
import com.agropulso.domain.repository.PropertyRepository;
import com.agropulso.domain.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Teste de INTEGRACAO com Postgres real (Testcontainers + @ServiceConnection).
 * Valida Flyway e, principalmente, o isolamento multi-tenant:
 * um usuario nao pode enxergar propriedades de outro.
 */
@SpringBootTest
class PropertyIsolationIT extends AbstractPostgresIT {

    @Autowired UserRepository userRepository;
    @Autowired PropertyRepository propertyRepository;
    @Autowired PasswordEncoder passwordEncoder;

    private UUID ownerA;
    private UUID ownerB;

    @BeforeEach
    void setUp() {
        propertyRepository.deleteAll();
        userRepository.deleteAll();

        User a = userRepository.save(User.builder().name("Produtor A")
                .email("a@test.com").passwordHash(passwordEncoder.encode("senha12345"))
                .role(Role.PRODUTOR).enabled(true).build());
        User b = userRepository.save(User.builder().name("Produtor B")
                .email("b@test.com").passwordHash(passwordEncoder.encode("senha12345"))
                .role(Role.PRODUTOR).enabled(true).build());
        ownerA = a.getId();
        ownerB = b.getId();

        propertyRepository.save(Property.builder().ownerId(ownerA).name("Fazenda do A").build());
        propertyRepository.save(Property.builder().ownerId(ownerB).name("Fazenda do B").build());
    }

    @Test
    void cadaUsuarioVeApenasSuasPropriedades() {
        List<Property> doA = propertyRepository.findAllAccessible(ownerA);
        List<Property> doB = propertyRepository.findAllAccessible(ownerB);

        assertThat(doA).hasSize(1);
        assertThat(doA.get(0).getName()).isEqualTo("Fazenda do A");
        assertThat(doB).hasSize(1);
        assertThat(doB.get(0).getName()).isEqualTo("Fazenda do B");
    }

    @Test
    void usuarioNaoConsegueAcessarPropriedadeDeOutroPorId() {
        Property doB = propertyRepository.findByOwnerId(ownerB).get(0);

        assertThat(propertyRepository.findAccessibleById(doB.getId(), ownerA)).isEmpty();
        assertThat(propertyRepository.findAccessibleById(doB.getId(), ownerB)).isPresent();
    }

    @Test
    void flywayCriouAsTabelas() {
        // Se o Flyway nao tivesse rodado, o contexto nao subiria e os testes acima falhariam.
        assertThat(propertyRepository.count()).isEqualTo(2);
    }
}
