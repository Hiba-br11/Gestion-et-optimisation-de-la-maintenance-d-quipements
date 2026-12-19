package tn.enetcom.maintenance;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import tn.enetcom.maintenance.dto.UtilisateurRequest;
import tn.enetcom.maintenance.model.Role;
import tn.enetcom.maintenance.model.Utilisateur;
import tn.enetcom.maintenance.repository.TechnicienRepository;
import tn.enetcom.maintenance.repository.UtilisateurRepository;
import tn.enetcom.maintenance.service.UtilisateurService;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UtilisateurServiceTest {

    @Mock
    private UtilisateurRepository repository;

    @Mock
    private TechnicienRepository technicienRepository;

    @Mock
    private PasswordEncoder encoder;

    @InjectMocks
    private UtilisateurService service;

    @Test
    void creerHashMotDePasseEtIgnoreTechnicienPourNonTechnicien() {
        UtilisateurRequest request = new UtilisateurRequest(
                "Rania Bouhima", "rania@test.local", "Test@1234", Role.DEMANDEUR, 99L);

        when(repository.findByEmail("rania@test.local")).thenReturn(Optional.empty());
        when(encoder.encode("Test@1234")).thenReturn("hash-encode");
        when(repository.save(any(Utilisateur.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.creer(request);

        ArgumentCaptor<Utilisateur> captor = ArgumentCaptor.forClass(Utilisateur.class);
        verify(repository).save(captor.capture());
        assertEquals("hash-encode", captor.getValue().getMotDePasseHash());
        assertEquals(Role.DEMANDEUR, captor.getValue().getRole());
        assertNull(captor.getValue().getTechnicien());
        verify(technicienRepository, never()).findById(99L);
    }

    @Test
    void creerRefuseEmailDejaUtilise() {
        UtilisateurRequest request = new UtilisateurRequest(
                "Rania Bouhima", "rania@test.local", "Test@1234", Role.DEMANDEUR, null);

        when(repository.findByEmail("rania@test.local"))
                .thenReturn(Optional.of(new Utilisateur()));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> service.creer(request));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(repository, never()).save(any(Utilisateur.class));
    }
}
