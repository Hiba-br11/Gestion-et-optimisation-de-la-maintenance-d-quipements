package tn.enetcom.maintenance.service;

import lombok.RequiredArgsConstructor;
import optimisation.algo.PlanificationService;
import optimisation.algo.RechercheLocale;
import optimisation.algo.Score;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tn.enetcom.maintenance.model.*;
import tn.enetcom.maintenance.repository.*;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
@RequiredArgsConstructor
public class PlanningService {
    public record Intervention(Long id, String code, String equipement, String lieu,
                               int duree, Priorite priorite, Statut statut) {}
    public record Jour(LocalDate date, boolean indisponible, int charge, List<Intervention> interventions) {}
    public record Ligne(Long technicienId, String prenom, List<Jour> jours) {}

    public record DemandeAffectation(Long demandeId, Long technicienId, LocalDate jour) {}

    public record AffectationProposee(Long demandeId, String code, String equipement, String lieu,
                                      Competence categorie, Priorite priorite, int duree,
                                      LocalDate dateSignalement, int score,
                                      Long technicienId, String technicien, LocalDate jour) {}

    public record DemandeNonAffectee(Long demandeId, String code, String equipement, String lieu,
                                     Competence categorie, Priorite priorite, int duree,
                                     LocalDate dateSignalement, int score, boolean critique, String raison) {}

    public record ChargeTechnicien(Long technicienId, String prenom, boolean indisponible,
                                   int chargeExistante, int chargeProposee, int chargeTotale, int capacite) {}

    public record ComparaisonAlgo(int valeurGlouton, int critiquesNonTraiteesGlouton,
                                  int nbAffecteesGlouton, int nbNonAffecteesGlouton,
                                  int valeurOrdreArrivee, int critiquesNonTraiteesOrdreArrivee,
                                  int nbAffecteesOrdreArrivee, int nbNonAffecteesOrdreArrivee,
                                  int valeurOptimisee, int critiquesNonTraiteesOptimisee,
                                  int nbAffecteesOptimisee, int nbNonAffecteesOptimisee,
                                  int gainGlouton, int gainRechercheLocale, int gainTotal) {}

    public record PropositionPlanning(LocalDate jour, boolean avecRechercheLocale, int valeurTotale,
                                      List<AffectationProposee> affectations,
                                      List<DemandeNonAffectee> nonAffectees,
                                      List<ChargeTechnicien> chargesTechniciens,
                                      ComparaisonAlgo comparaison) {}

    private record TechJour(Long technicienId, LocalDate jour) {}
    private record AffectationValidee(Demande demande, Utilisateur technicien, LocalDate jour) {}

    private final DemandeRepository demandes;
    private final UtilisateurRepository utilisateurs;
    private final TechnicienService techniciens;
    private final ConflitService conflits;
    private final DemandeService demandeService;
    private final PlanificationService planificationAlgo = new PlanificationService();

    /** Responsable : tous les techniciens. Technicien : seulement lui. */
    public List<Ligne> planning(LocalDate debut, int nbJours, String email) {
        Utilisateur u = demandeService.connecte(email);
        if (u.getRole() == Role.DEMANDEUR) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès refusé");
        }
        if (nbJours < 1 || nbJours > 31) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "nbJours doit être entre 1 et 31");
        }
        return utilisateurs.findAll().stream()
                .filter(t -> t.getRole() == Role.TECHNICIEN && t.getTechnicien() != null)
                .filter(t -> u.getRole() == Role.RESPONSABLE || t.getId().equals(u.getId()))
                .map(t -> new Ligne(t.getId(), t.getTechnicien().getPrenom(),
                        debut.datesUntil(debut.plusDays(nbJours)).map(j -> jour(t, j)).toList()))
                .toList();
    }

    private Jour jour(Utilisateur t, LocalDate date) {
        List<Intervention> liste = demandes.findByTechnicienIdAndDatePlanifiee(t.getId(), date).stream()
                .filter(d -> d.getStatut() != Statut.ANNULEE)
                .map(d -> new Intervention(d.getId(), d.getCode(), d.getEquipement().getDesignation(),
                        d.getEquipement().getLieu(), d.getDureeEstimee(), d.getPriorite(), d.getStatut()))
                .toList();
        return new Jour(date, techniciens.estIndisponible(t.getTechnicien().getId(), date),
                liste.stream().mapToInt(Intervention::duree).sum(), liste);
    }

    /** Affectation manuelle par le responsable. */
    public Demande affecter(Long demandeId, Long technicienId, LocalDate jour) {
        if (demandeId == null || technicienId == null || jour == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "demandeId, technicienId et jour obligatoires");
        }
        Demande d = demandeService.trouver(demandeId);
        Utilisateur t = utilisateurs.findById(technicienId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Technicien introuvable"));
        conflits.verifierAffectation(d, t, jour);
        d.setTechnicien(t);
        d.setDatePlanifiee(jour);
        d.setStatut(Statut.ASSIGNEE);
        return d;
    }

    /** Génère une proposition de planning optimisé sans rien enregistrer en base. */
    @Transactional(readOnly = true)
    public PropositionPlanning generer(LocalDate jour, boolean avecRechercheLocale) {
        if (jour == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le jour est obligatoire");
        }

        List<Utilisateur> techUtilisateurs = utilisateurs.findAll().stream()
                .filter(t -> t.getRole() == Role.TECHNICIEN && t.getTechnicien() != null)
                .sorted(Comparator.comparing(t -> t.getTechnicien().getPrenom(), String.CASE_INSENSITIVE_ORDER))
                .toList();

        List<Demande> demandesOuvertes = demandes.findAll().stream()
                .filter(d -> d.getStatut() == Statut.OUVERTE)
                .filter(d -> !d.getDateSignalement().isAfter(jour))
                .toList();

        Map<Integer, Utilisateur> techParIdAlgo = new HashMap<>();
        List<optimisation.modele.Technicien> techsAlgo = new ArrayList<>();
        Map<optimisation.modele.Technicien, Integer> chargesExistantes = new HashMap<>();

        for (Utilisateur u : techUtilisateurs) {
            Technicien fiche = u.getTechnicien();
            int idAlgo = Math.toIntExact(u.getId());
            Set<optimisation.modele.Categorie> competences = fiche.getCompetences().stream()
                    .map(c -> optimisation.modele.Categorie.valueOf(c.name()))
                    .collect(Collectors.toSet());
            Set<LocalDate> indispos = new HashSet<>();
            if (fiche.getIndisponibilites() != null) {
                fiche.getIndisponibilites().forEach(i -> indispos.add(i.getDate()));
            }
            if (techniciens.estIndisponible(fiche.getId(), jour)) {
                indispos.add(jour);
            }
            optimisation.modele.Technicien techAlgo = new optimisation.modele.Technicien(
                    idAlgo, fiche.getPrenom(), competences, indispos);
            techParIdAlgo.put(idAlgo, u);
            techsAlgo.add(techAlgo);
            chargesExistantes.put(techAlgo, conflits.charge(u.getId(), jour));
        }

        Map<Integer, Demande> demandeParIdAlgo = new HashMap<>();
        List<optimisation.modele.Demande> demandesAlgo = new ArrayList<>();

        for (Demande d : demandesOuvertes) {
            int idAlgo = Math.toIntExact(d.getId());
            optimisation.modele.Demande dAlgo = new optimisation.modele.Demande(
                    idAlgo,
                    optimisation.modele.Categorie.valueOf(d.getCategorie().name()),
                    optimisation.modele.Priorite.valueOf(d.getPriorite().name()),
                    d.getDureeEstimee(),
                    d.getDateSignalement());
            demandeParIdAlgo.put(idAlgo, d);
            demandesAlgo.add(dAlgo);
        }

        optimisation.modele.ComparaisonResultat compGlouton =
                planificationAlgo.comparer(jour, demandesAlgo, techsAlgo, chargesExistantes, false);
        optimisation.modele.Planification glouton = compGlouton.algorithme();
        optimisation.modele.Planification ordreArrivee = compGlouton.ordreArrivee();
        optimisation.modele.Planification proposition = avecRechercheLocale
                ? RechercheLocale.ameliorer(glouton, techsAlgo, chargesExistantes)
                : glouton;

        Map<Long, Integer> chargeProposeeParTech = new HashMap<>();
        List<AffectationProposee> affectations = new ArrayList<>();

        for (optimisation.modele.Affectation a : proposition.getAffectations()) {
            Demande d = demandeParIdAlgo.get(a.demande().getId());
            Utilisateur t = techParIdAlgo.get(a.technicien().getId());
            chargeProposeeParTech.merge(t.getId(), d.getDureeEstimee(), Integer::sum);
            affectations.add(new AffectationProposee(
                    d.getId(),
                    d.getCode(),
                    d.getEquipement().getDesignation(),
                    d.getEquipement().getLieu(),
                    d.getCategorie(),
                    d.getPriorite(),
                    d.getDureeEstimee(),
                    d.getDateSignalement(),
                    Score.calculer(a.demande(), jour),
                    t.getId(),
                    t.getTechnicien().getPrenom(),
                    jour
            ));
        }

        List<DemandeNonAffectee> nonAffectees = proposition.getNonAffectees().stream()
                .sorted(Comparator
                        .comparingInt((optimisation.modele.Demande d) -> Score.calculer(d, jour)).reversed()
                        .thenComparing(optimisation.modele.Demande::getDateSignalement)
                        .thenComparingInt(optimisation.modele.Demande::getId))
                .map(dAlgo -> {
                    Demande d = demandeParIdAlgo.get(dAlgo.getId());
                    return new DemandeNonAffectee(
                            d.getId(),
                            d.getCode(),
                            d.getEquipement().getDesignation(),
                            d.getEquipement().getLieu(),
                            d.getCategorie(),
                            d.getPriorite(),
                            d.getDureeEstimee(),
                            d.getDateSignalement(),
                            Score.calculer(dAlgo, jour),
                            dAlgo.estCritique(),
                            raisonNonAffectation(dAlgo, jour, techsAlgo)
                    );
                })
                .toList();

        List<ChargeTechnicien> chargesTechniciens = techsAlgo.stream()
                .map(techAlgo -> {
                    Utilisateur u = techParIdAlgo.get(techAlgo.getId());
                    int existante = chargesExistantes.getOrDefault(techAlgo, 0);
                    int proposee = chargeProposeeParTech.getOrDefault(u.getId(), 0);
                    return new ChargeTechnicien(
                            u.getId(),
                            techAlgo.getPrenom(),
                            !techAlgo.estDisponible(jour),
                            existante,
                            proposee,
                            existante + proposee,
                            ConflitService.CAPACITE
                    );
                })
                .toList();

        int valeurGlouton = glouton.getValeurTotale();
        int valeurOrdreArrivee = ordreArrivee.getValeurTotale();
        int valeurOptimisee = proposition.getValeurTotale();

        ComparaisonAlgo comparaison = new ComparaisonAlgo(
                valeurGlouton,
                glouton.getNbCritiquesNonTraitees(),
                glouton.getAffectations().size(),
                glouton.getNonAffectees().size(),
                valeurOrdreArrivee,
                ordreArrivee.getNbCritiquesNonTraitees(),
                ordreArrivee.getAffectations().size(),
                ordreArrivee.getNonAffectees().size(),
                valeurOptimisee,
                proposition.getNbCritiquesNonTraitees(),
                proposition.getAffectations().size(),
                proposition.getNonAffectees().size(),
                valeurGlouton - valeurOrdreArrivee,
                valeurOptimisee - valeurGlouton,
                valeurOptimisee - valeurOrdreArrivee
        );

        return new PropositionPlanning(
                jour,
                avecRechercheLocale,
                valeurOptimisee,
                affectations,
                nonAffectees,
                chargesTechniciens,
                comparaison
        );
    }

    /** Valide et enregistre un lot d'affectations (tout ou rien) après vérification des conflits. */
    public List<Demande> valider(List<DemandeAffectation> propositions) {
        if (propositions == null || propositions.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Aucune affectation à valider");
        }

        Set<Long> demandesVues = new HashSet<>();
        Map<TechJour, Integer> chargeAjoutee = new HashMap<>();
        List<AffectationValidee> validees = new ArrayList<>();

        for (DemandeAffectation p : propositions) {
            if (p == null || p.demandeId() == null || p.technicienId() == null || p.jour() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "demandeId, technicienId et jour obligatoires pour chaque affectation");
            }
            if (!demandesVues.add(p.demandeId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "La demande " + p.demandeId() + " apparaît plusieurs fois dans la validation");
            }
            Demande d = demandeService.trouver(p.demandeId());
            Utilisateur t = utilisateurs.findById(p.technicienId()).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND, "Technicien introuvable"));

            conflits.verifierAffectation(d, t, p.jour());

            TechJour cle = new TechJour(t.getId(), p.jour());
            int existante = conflits.charge(t.getId(), p.jour());
            int dejaAjoutee = chargeAjoutee.getOrDefault(cle, 0);
            int total = existante + dejaAjoutee + d.getDureeEstimee();
            if (total > ConflitService.CAPACITE) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Capacité journalière dépassée pour " + t.getTechnicien().getPrenom()
                                + " le " + p.jour() + " : " + (existante + dejaAjoutee) + " h + "
                                + d.getDureeEstimee() + " h = " + total + " h pour " + ConflitService.CAPACITE + " h");
            }
            chargeAjoutee.put(cle, dejaAjoutee + d.getDureeEstimee());
            validees.add(new AffectationValidee(d, t, p.jour()));
        }

        List<Demande> enregistrees = new ArrayList<>(validees.size());
        for (AffectationValidee v : validees) {
            v.demande().setTechnicien(v.technicien());
            v.demande().setDatePlanifiee(v.jour());
            v.demande().setStatut(Statut.ASSIGNEE);
            enregistrees.add(v.demande());
        }
        return enregistrees;
    }

    private String raisonNonAffectation(optimisation.modele.Demande d, LocalDate jour,
                                        List<optimisation.modele.Technicien> techs) {
        List<optimisation.modele.Technicien> competents = techs.stream()
                .filter(t -> t.aCompetence(d.getCategorie()))
                .toList();
        if (competents.isEmpty()) {
            return "Aucun technicien n'a la compétence requise (" + d.getCategorie().name().toLowerCase() + ")";
        }
        boolean auMoinsUnDisponible = competents.stream().anyMatch(t -> t.estDisponible(jour));
        if (!auMoinsUnDisponible) {
            return "Aucun technicien compétent disponible le " + jour;
        }
        return "Capacité journalière insuffisante (" + ConflitService.CAPACITE + " h max par technicien)";
    }
}