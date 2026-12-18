package tn.enetcom.maintenance.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.enetcom.maintenance.dto.AuthResponse;
import tn.enetcom.maintenance.dto.LoginRequest;
import tn.enetcom.maintenance.dto.RegisterRequest;
import tn.enetcom.maintenance.model.Role;
import tn.enetcom.maintenance.model.Utilisateur;
import tn.enetcom.maintenance.repository.UtilisateurRepository;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UtilisateurRepository repository;
    private final PasswordEncoder encoder;
    private final SecurityContextRepository securityContextRepository;

    public AuthResponse login(LoginRequest request, HttpServletRequest httpRequest,
                              HttpServletResponse httpResponse) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        Utilisateur utilisateur = repository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants invalides"));

        if (!encoder.matches(request.motDePasse(), utilisateur.getMotDePasseHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants invalides");
        }

        httpRequest.getSession(true);
        httpRequest.changeSessionId();

        List<SimpleGrantedAuthority> authorities = List.of(
                new SimpleGrantedAuthority("ROLE_" + utilisateur.getRole().name()));
        UserDetails principal = User.withUsername(utilisateur.getEmail())
                .password("")
                .authorities(authorities)
                .build();
        Authentication authentication = new UsernamePasswordAuthenticationToken(principal, null, authorities);

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        return toResponse(utilisateur);
    }

    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (repository.findByEmail(email).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cet e-mail est déjà utilisé");
        }

        Utilisateur utilisateur = new Utilisateur();
        utilisateur.setPrenom(request.nom().trim() + " " + request.prenom().trim());
        utilisateur.setEmail(email);
        utilisateur.setMotDePasseHash(encoder.encode(request.motDePasse()));
        utilisateur.setRole(Role.DEMANDEUR);
        utilisateur.setTechnicien(null);

        return toResponse(repository.save(utilisateur));
    }

    public void logout(HttpServletRequest request, HttpServletResponse response) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        SecurityContextHolder.clearContext();
    }

    private AuthResponse toResponse(Utilisateur utilisateur) {
        return new AuthResponse(
                utilisateur.getId(),
                utilisateur.getPrenom(),
                utilisateur.getEmail(),
                utilisateur.getRole());
    }
}
