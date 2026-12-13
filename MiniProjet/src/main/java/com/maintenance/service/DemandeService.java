package com.maintenance.service;

import com.maintenance.dao.CompteRenduDao;
import com.maintenance.dao.DemandeDao;
import com.maintenance.dto.DemandeForm;
import com.maintenance.exception.BusinessRuleException;
import com.maintenance.exception.RuleViolation;
import com.maintenance.model.*;          // Demande, Status, + Eya's User and Role
import com.maintenance.util.DBConnection;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

public class DemandeService {

    private final DemandeDao demandeDao;
    private final CompteRenduDao compteRenduDao;

    public DemandeService() {
        this(new DemandeDao(), new CompteRenduDao());
    }

    /** Constructor for tests: lets you pass mocked DAOs. */
    public DemandeService(DemandeDao demandeDao, CompteRenduDao compteRenduDao) {
        this.demandeDao = demandeDao;
        this.compteRenduDao = compteRenduDao;
    }

    // ================================================================ CREATE

    public Demande create(DemandeForm form, User user) throws SQLException {
        requireUser(user);
        if (user.getRole() == Role.TECHNICIEN) {
            throw new BusinessRuleException(RuleViolation.ACCES_REFUSE,
                    "Un technicien ne peut pas signaler de demande.");
        }
        requireComplete(form);

        Demande d = new Demande();
        d.setEquipementId(form.getEquipementId());
        d.setCategory(form.getCategory());
        d.setPriority(form.getPriority());
        d.setEstimatedHours(form.getEstimatedHours());
        d.setReportDate(form.getReportDate() != null ? form.getReportDate() : LocalDate.now());
        d.setStatus(Status.OUVERTE);
        d.setRequesterId(user.getId());          // from the session, never from the form

        requireValidDuration(d);
        demandeDao.insert(d);
        return d;
    }

    // ================================================================ UPDATE

    /** Null fields in the form mean "keep the current value". */
    public Demande update(int id, DemandeForm form, User user) throws SQLException {
        requireUser(user);
        if (form == null) throw new BusinessRuleException(RuleViolation.DONNEES_MANQUANTES);
        Demande d = demandeDao.findById(id).orElseThrow(this::notFound);
        if (!canSee(d, user)) throw notFound();
        requireCanEdit(d, user);

        int equipement   = form.getEquipementId() != null ? form.getEquipementId()  : d.getEquipementId();
        Category cat     = form.getCategory()     != null ? form.getCategory()      : d.getCategory();
        Priority prio    = form.getPriority()     != null ? form.getPriority()      : d.getPriority();
        double hours     = form.getEstimatedHours() != null ? form.getEstimatedHours() : d.getEstimatedHours();
        LocalDate report = form.getReportDate()   != null ? form.getReportDate()    : d.getReportDate();

        // Once assigned, only the priority can change: changing category, duration
        // or report date would silently break skill/capacity checks already done.
        if (d.getStatus() != Status.OUVERTE) {
            boolean otherChanged = equipement != d.getEquipementId()
                    || cat != d.getCategory()
                    || Double.compare(hours, d.getEstimatedHours()) != 0
                    || !report.equals(d.getReportDate());
            if (otherChanged) {
                throw new BusinessRuleException(RuleViolation.MODIFICATION_REFUSEE,
                        "Seule la priorité peut être modifiée une fois la demande affectée.");
            }
        }

        d.setEquipementId(equipement);
        d.setCategory(cat);
        d.setPriority(prio);
        d.setEstimatedHours(hours);
        d.setReportDate(report);
        requireValidDuration(d);

        if (!demandeDao.updateDetails(d)) throw notFound();   // deleted in the meantime
        return d;
    }

    // ============================================================ READ (by role)

    public List<Demande> listFor(User user) throws SQLException {
        requireUser(user);
        switch (user.getRole()) {
            case RESPONSABLE: return demandeDao.findAll();
            case DEMANDEUR:   return demandeDao.findByRequester(user.getId());
            case TECHNICIEN:  return demandeDao.findByTechnician(user.getId());
            default:          throw new BusinessRuleException(RuleViolation.ACCES_REFUSE);
        }
    }

    public Demande getFor(int id, User user) throws SQLException {
        requireUser(user);
        Demande d = demandeDao.findById(id).orElseThrow(this::notFound);
        if (!canSee(d, user)) throw notFound();               // same answer as "doesn't exist"
        if (d.getStatus() == Status.TERMINEE) {
            compteRenduDao.findByDemandeId(id).ifPresent(d::setCompteRendu);
        }
        return d;
    }

    /** THE visibility rule. Reused by every method that exposes a request. */
    public boolean canSee(Demande d, User user) {
        if (d == null || user == null || user.getRole() == null) return false;
        switch (user.getRole()) {
            case RESPONSABLE: return true;
            case DEMANDEUR:   return d.getRequesterId() == user.getId();
            case TECHNICIEN:  return Objects.equals(d.getTechnicianId(), user.getId());
            default:          return false;
        }
    }

    // ============================================================== helpers

    private void requireUser(User user) {
        if (user == null || user.getRole() == null) {
            throw new BusinessRuleException(RuleViolation.ACCES_REFUSE);
        }
    }

    private void requireComplete(DemandeForm f) {
        if (f == null) throw new BusinessRuleException(RuleViolation.DONNEES_MANQUANTES);
        if (f.getEquipementId() == null)   missing("équipement");
        if (f.getCategory() == null)       missing("catégorie");
        if (f.getPriority() == null)       missing("priorité");
        if (f.getEstimatedHours() == null) missing("durée estimée");
    }

    private void missing(String field) {
        throw new BusinessRuleException(RuleViolation.DONNEES_MANQUANTES, "Champ manquant : " + field + ".");
    }

    private void requireValidDuration(Demande d) {
        if (!d.hasValidDuration()) {
            throw new BusinessRuleException(RuleViolation.DUREE_INVALIDE,
                    "Valeur reçue : " + d.getEstimatedHours() + " h.");
        }
    }

    private void requireCanEdit(Demande d, User user) {
        if (d.getStatus().isFinal()) {
            throw new BusinessRuleException(RuleViolation.MODIFICATION_REFUSEE,
                    "La demande est déjà " + d.getStatus().name().toLowerCase() + ".");
        }
        switch (user.getRole()) {
            case RESPONSABLE:
                return;
            case DEMANDEUR:
                if (d.getStatus() != Status.OUVERTE) {
                    throw new BusinessRuleException(RuleViolation.MODIFICATION_REFUSEE,
                            "Un demandeur ne peut modifier qu'une demande encore ouverte.");
                }
                return;
            default:
                throw new BusinessRuleException(RuleViolation.MODIFICATION_REFUSEE);
        }
    }

    private BusinessRuleException notFound() {
        return new BusinessRuleException(RuleViolation.DEMANDE_INTROUVABLE);
    }

    /** ASSIGNEE -> EN_COURS, by the assigned technician. */
    public Demande startWork(int id, User user) throws SQLException {
        requireUser(user);
        requireTechnician(user);
        Demande d = load(id);

        requireTransition(d, Status.EN_COURS);     // 1. is the move possible?
        requireAssignedTo(d, user);                // 2. is it MY request?

        if (!demandeDao.updateStatus(id, Status.ASSIGNEE, Status.EN_COURS)) {
            throw new BusinessRuleException(RuleViolation.CONFLIT_CONCURRENT);
        }
        d.setStatus(Status.EN_COURS);
        return d;
    }

    // ================================================================ FINISH

    /** EN_COURS -> TERMINEE, by the assigned technician, with a complete report. */
    public Demande finish(int id, CompteRenduForm form, User user) throws SQLException {
        requireUser(user);
        requireTechnician(user);
        Demande d = load(id);

        requireTransition(d, Status.TERMINEE);     // 1. possible? (Hela / D3 stops here)
        requireAssignedTo(d, user);                // 2. mine?     (Walid / D4 stops here)

        CompteRendu cr = buildReport(id, form);    // 3. complete report?
        if (!cr.isComplete()) {
            throw new BusinessRuleException(RuleViolation.COMPTE_RENDU_MANQUANT,
                    "Renseignez la cause, l'action réalisée, la durée réelle et la date de fin.");
        }
        if (cr.getEndDate().isBefore(d.getReportDate())) {
            throw new BusinessRuleException(RuleViolation.DATE_INVALIDE,
                    "La date de fin est antérieure à la date de signalement.");
        }

        // Two tables change: both succeed or none (transaction)
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                if (!demandeDao.updateStatus(c, id, Status.EN_COURS, Status.TERMINEE)) {
                    throw new BusinessRuleException(RuleViolation.CONFLIT_CONCURRENT);
                }
                compteRenduDao.insert(c, cr);
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        }
        d.setStatus(Status.TERMINEE);
        d.setCompteRendu(cr);
        return d;
    }

    // ================================================================ CANCEL

    /** Requester: own request, OUVERTE or ASSIGNEE. Manager: anything not finished. */
    public Demande cancel(int id, User user) throws SQLException {
        requireUser(user);
        Demande d = load(id);

        switch (user.getRole()) {
            case DEMANDEUR:
                if (!canSee(d, user)) throw notFound();            // not his request
                if (d.getStatus() != Status.OUVERTE && d.getStatus() != Status.ASSIGNEE) {
                    throw new BusinessRuleException(RuleViolation.ANNULATION_REFUSEE,
                            "Une demande " + label(d.getStatus())
                                    + " ne peut être annulée que par le responsable.");
                }
                break;
            case RESPONSABLE:
                requireTransition(d, Status.ANNULEE);              // blocks TERMINEE / ANNULEE
                break;
            default:
                throw new BusinessRuleException(RuleViolation.ACCES_REFUSE,
                        "Un technicien ne peut pas annuler une demande.");
        }

        Status from = d.getStatus();
        if (!demandeDao.updateStatus(id, from, Status.ANNULEE)) {
            throw new BusinessRuleException(RuleViolation.CONFLIT_CONCURRENT);
        }
        d.setStatus(Status.ANNULEE);
        return d;
    }

    // ======================================================== MARK AS ASSIGNED

    /**
     * OUVERTE -> ASSIGNEE. Called by Mohamed's assignment code.
     * It does NOT check skill, availability or capacity: Mohamed must do it BEFORE calling.
     */
    public Demande markAssigned(int id, int technicianId, LocalDate plannedDay, User user)
            throws SQLException {
        requireUser(user);
        if (technicianId <= 0) {
            throw new BusinessRuleException(RuleViolation.DONNEES_MANQUANTES,
                    "Technicien invalide.");
        }
        if (user.getRole() != Role.RESPONSABLE) {
            throw new BusinessRuleException(RuleViolation.ACCES_REFUSE,
                    "Seul le responsable peut affecter une demande.");
        }
        if (plannedDay == null) {
            throw new BusinessRuleException(RuleViolation.DONNEES_MANQUANTES, "Jour planifié manquant.");
        }
        Demande d = load(id);
        requireTransition(d, Status.ASSIGNEE);
        if (plannedDay.isBefore(d.getReportDate())) {
            throw new BusinessRuleException(RuleViolation.DATE_INVALIDE,
                    "Le jour planifié est antérieur à la date de signalement.");
        }

        if (!demandeDao.assign(id, technicianId, plannedDay)) {
            throw new BusinessRuleException(RuleViolation.CONFLIT_CONCURRENT);
        }
        d.setTechnicianId(technicianId);
        d.setPlannedDate(plannedDay);
        d.setStatus(Status.ASSIGNEE);
        return d;
    }

    // =========================================================== helpers (2)

    /** Loads WITHOUT visibility filter: transitions need to answer "not yours", not "not found". */
    private Demande load(int id) throws SQLException {
        return demandeDao.findById(id).orElseThrow(this::notFound);
    }

    private void requireTechnician(User user) {
        if (user.getRole() != Role.TECHNICIEN) {
            throw new BusinessRuleException(RuleViolation.ACCES_REFUSE,
                    "Action réservée au technicien.");
        }
    }

    private void requireTransition(Demande d, Status target) {
        if (!d.getStatus().canGoTo(target)) {
            throw new BusinessRuleException(RuleViolation.TRANSITION_INTERDITE,
                    "Statut actuel : " + label(d.getStatus()) + ", statut demandé : " + label(target) + ".");
        }
    }

    private void requireAssignedTo(Demande d, User user) {
        if (!Objects.equals(d.getTechnicianId(), user.getId())) {
            throw new BusinessRuleException(RuleViolation.DEMANDE_NON_AFFECTEE_A_VOUS);
        }
    }

    private CompteRendu buildReport(int demandeId, CompteRenduForm f) {
        CompteRendu cr = new CompteRendu();
        cr.setDemandeId(demandeId);
        if (f != null) {
            cr.setCause(f.getCause() == null ? null : f.getCause().trim());
            cr.setAction(f.getAction() == null ? null : f.getAction().trim());
            cr.setRealDuration(f.getRealDuration() == null ? 0 : f.getRealDuration());
            cr.setEndDate(f.getEndDate() != null ? f.getEndDate() : LocalDate.now());
        }
        return cr;
    }

    private String label(Status s) {
        return s.name().toLowerCase().replace('_', ' ');
    }
}