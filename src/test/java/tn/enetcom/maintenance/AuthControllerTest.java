package tn.enetcom.maintenance;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import tn.enetcom.maintenance.dto.LoginRequest;
import tn.enetcom.maintenance.model.Role;
import tn.enetcom.maintenance.model.Utilisateur;
import tn.enetcom.maintenance.repository.UtilisateurRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UtilisateurRepository repository;

    @Autowired
    private PasswordEncoder encoder;

    @Test
    void passwordEncoderAccepteHashPhp2y() {
        String hash = encoder.encode("Test@1234").replaceFirst("^\\$2a\\$", "\\$2y\\$");

        assertTrue(encoder.matches("Test@1234", hash));
    }

    @Test
    void loginValideCreeSessionEtRetourneRole() throws Exception {
        seed("responsable@test.local", Role.RESPONSABLE, "Test@1234");

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("responsable@test.local", "Test@1234"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("responsable@test.local"))
                .andExpect(jsonPath("$.role").value("RESPONSABLE"))
                .andReturn();

        assertNotNull(result.getRequest().getSession(false));
    }

    @Test
    void loginAvecMauvaisMotDePasseEst401() throws Exception {
        seed("technicien@test.local", Role.TECHNICIEN, "Test@1234");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("technicien@test.local", "MauvaisMotDePasse"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void inscriptionForceRoleDemandeur() throws Exception {
        String corps = """
                {
                  "nom": "Nouveau",
                  "prenom": "Compte",
                  "email": "nouveau@test.local",
                  "motDePasse": "Test@1234",
                  "role": "RESPONSABLE"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corps))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("DEMANDEUR"));

        assertEquals(Role.DEMANDEUR,
                repository.findByEmail("nouveau@test.local").orElseThrow().getRole());
    }

    @Test
    void logoutInvalideSession() throws Exception {
        seed("demandeur@test.local", Role.DEMANDEUR, "Test@1234");

        MockHttpSession session = (MockHttpSession) mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("demandeur@test.local", "Test@1234"))))
                .andExpect(status().isOk())
                .andReturn()
                .getRequest()
                .getSession(false);

        assertNotNull(session);

        mockMvc.perform(post("/api/auth/logout").session(session))
                .andExpect(status().isNoContent());

        assertTrue(session.isInvalid());
    }

    @Test
    void routeProteeSansSessionEst401() throws Exception {
        mockMvc.perform(post("/api/equipements")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void demandeurNePeutPasEcrireSurEquipements() throws Exception {
        seed("rania@test.local", Role.DEMANDEUR, "Test@1234");

        MockHttpSession session = (MockHttpSession) mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("rania@test.local", "Test@1234"))))
                .andExpect(status().isOk())
                .andReturn()
                .getRequest()
                .getSession(false);

        mockMvc.perform(post("/api/equipements")
                        .session(session)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    private Utilisateur seed(String email, Role role, String motDePasse) {
        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setPrenom(email.substring(0, email.indexOf('@')));
        utilisateur.setEmail(email);
        utilisateur.setMotDePasseHash(
                encoder.encode(motDePasse).replaceFirst("^\\$2a\\$", "\\$2y\\$"));
        utilisateur.setRole(role);
        return repository.save(utilisateur);
    }
}
