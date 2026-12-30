package tn.enetcom.maintenance;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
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
import tn.enetcom.maintenance.model.*;
import tn.enetcom.maintenance.repository.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PlanningControllerTest {

    private static final LocalDate J16 = LocalDate.of(2026, 11, 16);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private TechnicienRepository technicienRepository;

    @Autowired
    private IndisponibiliteRepository indisponibiliteRepository;

    @Autowired
    private EquipementRepository equipementRepository;

    @Autowired
    private DemandeRepository demandeRepository;

    @Autowired
    private PasswordEncoder encoder;

    private MockHttpSession sessionResponsable;
    private MockHttpSession sessionTechnicien;
    private MockHttpSession sessionDemandeur;

    private Utilisateur samir;
    private Utilisateur hela;
    private Utilisateur walid;
    private Utilisateur demandeur;
    private Equipement equipement;

    private Demande d2;
    private Demande d3;
    private Demande d5;
    private Demande d6;
    private Demande d7;
    private Demande d8;
    private Demande d9;

    @BeforeEach
    void setUp() throws Exception {
        // Nettoyer et créer des utilisateurs avec des IDs volontairement distincts de Technicien.id
        utilisateur("mehdi@test.local", "Mehdi", Role.RESPONSABLE, null);
        demandeur = utilisateur("rania@test.local", "Rania", Role.DEMANDEUR, null);

        Technicien tSamir = technicien("Samir", Set.of(Competence.RESEAU, Competence.MATERIEL));
        Technicien tHela = technicien("Hela", Set.of(Competence.MATERIEL, Competence.LOGICIEL));
        Technicien tWalid = technicien("Walid", Set.of(Competence.LOGICIEL));

        samir = utilisateur("samir@test.local", "Samir", Role.TECHNICIEN, tSamir);
        hela = utilisateur("hela@test.local", "Hela", Role.TECHNICIEN, tHela);
        walid = utilisateur("walid@test.local", "Walid", Role.TECHNICIEN, tWalid);

        equipement = new Equipement();
        equipement.setDesignation("Serveur principal");
        equipement.setLieu("Salle serveurs");
        equipement = equipementRepository.save(equipement);

        // Données du scénario 5 (les IDs de tri sont respectés : D2..D9)
        d2 = demande("D2", Competence.RESEAU, Priorite.HAUTE, 3, LocalDate.of(2026, 11, 20));
        d3 = demande("D3", Competence.MATERIEL, Priorite.NORMALE, 2, LocalDate.of(2026, 11, 20));
        d5 = demande("D5", Competence.MATERIEL, Priorite.BASSE, 4, LocalDate.of(2026, 11, 9));
        d6 = demande("D6", Competence.RESEAU, Priorite.CRITIQUE, 6, LocalDate.of(2026, 11, 13));
        d7 = demande("D7", Competence.MATERIEL, Priorite.NORMALE, 3, LocalDate.of(2026, 11, 10));
        d8 = demande("D8", Competence.LOGICIEL, Priorite.HAUTE, 5, LocalDate.of(2026, 11, 12));
        d9 = demande("D9", Competence.RESEAU, Priorite.NORMALE, 4, LocalDate.of(2026, 11, 11));

        sessionResponsable = login("mehdi@test.local");
        sessionTechnicien = login("samir@test.local");
        sessionDemandeur = login("rania@test.local");
    }

    @Test
    void securiteGenererEtValiderReservesAuResponsable() throws Exception {
        String body = """
                { "jour": "2026-11-16" }
                """;

        mockMvc.perform(post("/api/planning/generer").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/planning/valider").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/planning/generer").session(sessionDemandeur)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/planning/valider").session(sessionTechnicien)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"affectations\":[]}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void genererSansRechercheLocaleReproduitScenario5GloutonEtNeModifiePasLaBase() throws Exception {
        String body = """
                { "jour": "2026-11-16", "avecRechercheLocale": false }
                """;

        MvcResult result = mockMvc.perform(post("/api/planning/generer")
                        .session(sessionResponsable)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jour").value("2026-11-16"))
                .andExpect(jsonPath("$.avecRechercheLocale").value(false))
                .andExpect(jsonPath("$.valeurTotale").value(66))
                .andExpect(jsonPath("$.affectations", hasSize(3)))
                .andExpect(jsonPath("$.nonAffectees", hasSize(2)))
                .andExpect(jsonPath("$.chargesTechniciens", hasSize(3)))
                .andExpect(jsonPath("$.comparaison.valeurGlouton").value(66))
                .andExpect(jsonPath("$.comparaison.critiquesNonTraiteesGlouton").value(0))
                .andExpect(jsonPath("$.comparaison.valeurOrdreArrivee").value(54))
                .andExpect(jsonPath("$.comparaison.critiquesNonTraiteesOrdreArrivee").value(1))
                .andExpect(jsonPath("$.comparaison.gainGlouton").value(12))
                .andExpect(jsonPath("$.comparaison.gainRechercheLocale").value(0))
                .andExpect(jsonPath("$.comparaison.gainTotal").value(12))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        Map<String, String> affs = new HashMap<>();
        for (JsonNode a : json.get("affectations")) {
            affs.put(a.get("code").asText(), a.get("technicien").asText());
            assertEquals("2026-11-16", a.get("jour").asText());
        }
        assertEquals(Map.of("D6", "Samir", "D8", "Hela", "D7", "Hela"), affs);

        // Vérifier que les IDs renvoyés sont bien des Utilisateur.id (pas Technicien.id)
        for (JsonNode a : json.get("affectations")) {
            if ("D6".equals(a.get("code").asText())) {
                assertEquals(samir.getId(), a.get("technicienId").asLong());
            }
        }

        // Vérifier qu'aucune demande n'a été modifiée en base avant validation
        for (Demande d : demandeRepository.findAll()) {
            assertEquals(Statut.OUVERTE, d.getStatut());
            assertNull(d.getTechnicien());
            assertNull(d.getDatePlanifiee());
        }
    }

    @Test
    void genererAvecRechercheLocaleParDefautAtteint74() throws Exception {
        String body = """
                { "jour": "2026-11-16" }
                """;

        MvcResult result = mockMvc.perform(post("/api/planning/generer")
                        .session(sessionResponsable)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avecRechercheLocale").value(true))
                .andExpect(jsonPath("$.valeurTotale").value(74))
                .andExpect(jsonPath("$.affectations", hasSize(4)))
                .andExpect(jsonPath("$.nonAffectees", hasSize(1)))
                .andExpect(jsonPath("$.nonAffectees[0].code").value("D9"))
                .andExpect(jsonPath("$.nonAffectees[0].raison", containsString("Capacité")))
                .andExpect(jsonPath("$.comparaison.valeurGlouton").value(66))
                .andExpect(jsonPath("$.comparaison.valeurOrdreArrivee").value(54))
                .andExpect(jsonPath("$.comparaison.valeurOptimisee").value(74))
                .andExpect(jsonPath("$.comparaison.gainGlouton").value(12))
                .andExpect(jsonPath("$.comparaison.gainRechercheLocale").value(8))
                .andExpect(jsonPath("$.comparaison.gainTotal").value(20))
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        Map<String, Integer> charges = new HashMap<>();
        for (JsonNode c : json.get("chargesTechniciens")) {
            charges.put(c.get("prenom").asText(), c.get("chargeTotale").asInt());
        }
        assertEquals(Map.of("Samir", 6, "Hela", 7, "Walid", 5), charges);
    }

    @Test
    void genererRespecteIndisponibiliteEtChargeExistante() throws Exception {
        // Rendre Hela indisponible le 16/11
        Indisponibilite indispo = new Indisponibilite();
        indispo.setTechnicien(hela.getTechnicien());
        indispo.setDate(J16);
        indispo.setMotif("Congé");
        indisponibiliteRepository.save(indispo);
        hela.getTechnicien().getIndisponibilites().add(indispo);

        // Donner déjà 4 h à Samir le 16/11 (D6=6h ne passe plus, mais D9=4h passe)
        Demande deja = demande("D1", Competence.RESEAU, Priorite.NORMALE, 4, LocalDate.of(2026, 11, 1));
        deja.setTechnicien(samir);
        deja.setDatePlanifiee(J16);
        deja.setStatut(Statut.ASSIGNEE);
        demandeRepository.save(deja);

        MvcResult result = mockMvc.perform(post("/api/planning/generer")
                        .session(sessionResponsable)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jour\":\"2026-11-16\",\"avecRechercheLocale\":true}"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        for (JsonNode c : json.get("chargesTechniciens")) {
            if ("Hela".equals(c.get("prenom").asText())) {
                assertTrue(c.get("indisponible").asBoolean());
                assertEquals(0, c.get("chargeProposee").asInt());
            }
            if ("Samir".equals(c.get("prenom").asText())) {
                assertEquals(4, c.get("chargeExistante").asInt());
                assertTrue(c.get("chargeTotale").asInt() <= 8);
            }
        }
        // Aucune affectation ne doit être attribuée à Hela
        for (JsonNode a : json.get("affectations")) {
            assertNotEquals("Hela", a.get("technicien").asText());
        }
    }

    @Test
    void genererSansJourRetourne400() throws Exception {
        mockMvc.perform(post("/api/planning/generer")
                        .session(sessionResponsable)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreur").exists());
    }

    @Test
    void validerEnregistreLaPropositionEtEstVisibleDansGetPlanning() throws Exception {
        // Générer d'abord la proposition
        MvcResult gen = mockMvc.perform(post("/api/planning/generer")
                        .session(sessionResponsable)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jour\":\"2026-11-16\",\"avecRechercheLocale\":true}"))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode proposition = objectMapper.readTree(gen.getResponse().getContentAsString());

        // Renvoyer directement la liste affectations (avec tous les champs JSON en plus)
        String validationBody = objectMapper.writeValueAsString(
                Map.of("affectations", proposition.get("affectations")));

        mockMvc.perform(post("/api/planning/valider")
                        .session(sessionResponsable)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validationBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[*].statut", everyItem(is("ASSIGNEE"))));

        // Vérifier la persistance en base
        assertEquals(Statut.ASSIGNEE, demandeRepository.findById(d6.getId()).orElseThrow().getStatut());
        assertEquals(samir.getId(), demandeRepository.findById(d6.getId()).orElseThrow().getTechnicien().getId());
        assertEquals(Statut.ASSIGNEE, demandeRepository.findById(d8.getId()).orElseThrow().getStatut());
        assertEquals(walid.getId(), demandeRepository.findById(d8.getId()).orElseThrow().getTechnicien().getId());
        assertEquals(Statut.OUVERTE, demandeRepository.findById(d9.getId()).orElseThrow().getStatut());

        // Vérifier GET /api/planning reflète les interventions validées
        mockMvc.perform(get("/api/planning")
                        .param("debut", "2026-11-16")
                        .param("nbJours", "1")
                        .session(sessionResponsable))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    void validerEstAtomiqueEnCasDeConflitCompetenceOuCapacite() throws Exception {
        // 1. Conflit de compétence sur la 2e ligne : rien ne doit être enregistré
        String competenceInvalide = """
                {
                  "affectations": [
                    { "demandeId": %d, "technicienId": %d, "jour": "2026-11-16" },
                    { "demandeId": %d, "technicienId": %d, "jour": "2026-11-16" }
                  ]
                }
                """.formatted(d6.getId(), samir.getId(), d9.getId(), walid.getId());

        mockMvc.perform(post("/api/planning/valider")
                        .session(sessionResponsable)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(competenceInvalide))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.erreur", containsString("Compétence")));

        assertEquals(Statut.OUVERTE, demandeRepository.findById(d6.getId()).orElseThrow().getStatut());

        // 2. Dépassement de capacité cumulée dans le même lot (D6=6h + D9=4h = 10h > 8h)
        String capaciteDepassee = """
                {
                  "affectations": [
                    { "demandeId": %d, "technicienId": %d, "jour": "2026-11-16" },
                    { "demandeId": %d, "technicienId": %d, "jour": "2026-11-16" }
                  ]
                }
                """.formatted(d6.getId(), samir.getId(), d9.getId(), samir.getId());

        mockMvc.perform(post("/api/planning/valider")
                        .session(sessionResponsable)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(capaciteDepassee))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.erreur", containsString("Capacité")));

        assertEquals(Statut.OUVERTE, demandeRepository.findById(d6.getId()).orElseThrow().getStatut());
        assertEquals(Statut.OUVERTE, demandeRepository.findById(d9.getId()).orElseThrow().getStatut());

        // 3. Doublon de demandeId dans le même lot
        String doublon = """
                {
                  "affectations": [
                    { "demandeId": %d, "technicienId": %d, "jour": "2026-11-16" },
                    { "demandeId": %d, "technicienId": %d, "jour": "2026-11-16" }
                  ]
                }
                """.formatted(d6.getId(), samir.getId(), d6.getId(), samir.getId());

        mockMvc.perform(post("/api/planning/valider")
                        .session(sessionResponsable)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(doublon))
                .andExpect(status().isConflict());

        // 4. Lot vide
        mockMvc.perform(post("/api/planning/valider")
                        .session(sessionResponsable)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"affectations\":[]}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void affectationManuelleExistanteFonctionneToujours() throws Exception {
        String body = """
                { "demandeId": %d, "technicienId": %d, "jour": "2026-11-16" }
                """.formatted(d6.getId(), samir.getId());

        mockMvc.perform(post("/api/planning/affectations")
                        .session(sessionResponsable)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("D6"))
                .andExpect(jsonPath("$.statut").value("ASSIGNEE"))
                .andExpect(jsonPath("$.datePlanifiee").value("2026-11-16"));
    }

    private Technicien technicien(String prenom, Set<Competence> competences) {
        Technicien t = new Technicien();
        t.setPrenom(prenom);
        t.getCompetences().addAll(competences);
        return technicienRepository.save(t);
    }

    private Utilisateur utilisateur(String email, String prenom, Role role, Technicien tech) {
        Utilisateur u = new Utilisateur();
        u.setEmail(email);
        u.setPrenom(prenom);
        u.setRole(role);
        u.setTechnicien(tech);
        u.setMotDePasseHash(encoder.encode("Test@1234"));
        return utilisateurRepository.save(u);
    }

    private Demande demande(String code, Competence cat, Priorite priorite, int duree, LocalDate date) {
        Demande d = new Demande();
        d.setCode(code);
        d.setEquipement(equipement);
        d.setDemandeur(demandeur);
        d.setCategorie(cat);
        d.setPriorite(priorite);
        d.setDureeEstimee(duree);
        d.setDateSignalement(date);
        d.setStatut(Statut.OUVERTE);
        return demandeRepository.save(d);
    }

    private MockHttpSession login(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, "Test@1234"))))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }
}