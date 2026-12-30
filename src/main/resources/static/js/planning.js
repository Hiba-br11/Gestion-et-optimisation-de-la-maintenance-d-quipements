"use strict";

/*
 * Planning responsable — adapté à PlanningController, api.js, app.css et planning.css.
 * GET  /api/planning?debut=YYYY-MM-DD&nbJours=31
 * POST /api/planning/affectations
 * POST /api/planning/generer
 * POST /api/planning/valider
 */
document.addEventListener("DOMContentLoaded", () => {
    const $ = (id) => document.getElementById(id);

    // Planning enregistré
    const tableBody = $("tableBody");
    const searchInput = $("searchInput");
    const technicienFilter = $("technicienFilter");
    const dateFilter = $("dateFilter");
    const countInfo = $("countInfo");
    const stateBox = $("stateBox");
    const banner = $("banner");
    const flash = $("flash");

    // Modale d'affectation manuelle
    const affecterBtn = $("affecterBtn");
    const affecterDialog = $("affecterDialog");
    const affecterForm = $("affecterForm");
    const demandeSelect = $("demandeId");
    const technicienSelect = $("technicienId");
    const datePlanifiee = $("datePlanifiee");
    const demandeError = $("demandeError");
    const technicienError = $("technicienError");
    const dateError = $("dateError");
    const formError = $("formError");
    const confirmBtn = $("confirmAffectationBtn");

    // Optimisation / proposition
    const optDate = $("optDate");
    const optRechercheLocale = $("optRechercheLocale");
    const genererBtn = $("genererBtn");
    const resultatsOptimisation = $("resultatsOptimisation");
    const propMeta = $("propMeta");
    const propError = $("propError");
    const comparaisonGrid = $("comparaisonGrid");
    const chargesList = $("chargesList");
    const propAffCount = $("propAffCount");
    const propAffectationsBody = $("propAffectationsBody");
    const propAffEmpty = $("propAffEmpty");
    const propNonAffCount = $("propNonAffCount");
    const propNonAffecteesBody = $("propNonAffecteesBody");
    const propNonAffEmpty = $("propNonAffEmpty");
    const annulerPropBtn = $("annulerPropBtn");
    const validerPropBtn = $("validerPropBtn");

    let planning = [];
    let techniciens = [];
    let interventions = [];
    let proposition = null;
    let propAffectations = [];
    let propNonAffectees = [];

    const dateLocale = (d) => {
        const x = new Date(d);
        return new Date(x.getTime() - x.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
    };
    const aujourdHui = dateLocale(new Date());
    dateFilter.value = aujourdHui;
    optDate.value = aujourdHui;
    datePlanifiee.value = aujourdHui;

    const echapper = (v) => String(v ?? "").replace(/[&<>"']/g, (c) =>
        ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;" }[c]));
    const formatDate = (d) => (d ? new Date(d + "T00:00:00").toLocaleDateString("fr-FR") : "—");
    const libelleCat = (c) => ({ RESEAU: "Réseau", MATERIEL: "Matériel", LOGICIEL: "Logiciel" }[String(c ?? "").toUpperCase()] || c || "—");
    const signe = (n) => (n > 0 ? `+${n}` : String(n));

    function afficherMsg(el, msg) { el.textContent = msg; el.hidden = false; }
    function masquerMessages() { banner.hidden = true; flash.hidden = true; }
    function afficherErreur(msg) { afficherMsg(banner, msg); }
    function afficherSucces(msg) {
        afficherMsg(flash, msg);
        setTimeout(() => { flash.hidden = true; }, 5000);
    }

    function classePriorite(p) {
        const v = String(p ?? "").toUpperCase();
        if (v === "CRITIQUE") return "badge badge--danger";
        if (v === "HAUTE") return "badge badge--warning";
        if (v === "NORMALE") return "badge badge--info";
        return "badge badge--muted";
    }

    function classeStatut(s) {
        const v = String(s ?? "").toUpperCase();
        if (v === "TERMINEE") return "badge badge--success";
        if (v === "ANNULEE") return "badge badge--danger";
        if (v === "EN_COURS") return "badge badge--warning";
        return "badge badge--info";
    }

    /* ---- 1. Planning enregistré ---- */
    async function chargerPlanning() {
        planning = [];
        techniciens = [];
        interventions = [];

        tableBody.innerHTML = "";
        countInfo.textContent = "0 intervention(s)";
        stateBox.textContent = "Chargement du planning...";

        const debut = dateFilter.value || aujourdHui;
        try {
            const data = await api.get(`${ENDPOINTS.planning}?debut=${encodeURIComponent(debut)}&nbJours=31`);
            if (!Array.isArray(data)) throw new Error("Format de planning invalide.");

            planning = data;
            techniciens = planning.map((l) => ({ id: l.technicienId, prenom: l.prenom }));
            interventions = [];
            planning.forEach((ligne) => {
                (ligne.jours || []).forEach((jour) => {
                    (jour.interventions || []).forEach((it) => {
                        interventions.push({
                            ...it,
                            technicienId: ligne.technicienId,
                            technicien: ligne.prenom,
                            date: jour.date,
                            indisponible: jour.indisponible,
                            charge: jour.charge
                        });
                    });
                });
            });

            remplirFiltreTechniciens();
            afficherPlanning();
        } catch (err) {
            planning = [];
            techniciens = [];
            interventions = [];

            tableBody.innerHTML = "";
            countInfo.textContent = "0 intervention(s)";
            stateBox.textContent = "Impossible de charger le planning.";

            remplirFiltreTechniciens();
            afficherErreur(err.message);
        }
    }

    function remplirFiltreTechniciens() {
        const prev = technicienFilter.value;
        technicienFilter.innerHTML = '<option value="">Tous les techniciens</option>';
        techniciens.forEach((t) => {
            const o = document.createElement("option");
            o.value = t.id;
            o.textContent = t.prenom;
            technicienFilter.appendChild(o);
        });
        if (techniciens.some((t) => String(t.id) === prev)) technicienFilter.value = prev;
    }

    function afficherPlanning() {
        const q = searchInput.value.trim().toLowerCase();
        const tech = technicienFilter.value;
        const date = dateFilter.value;

        const filtre = interventions.filter((it) => {
            const txt = [
                it.code, it.equipement, it.lieu,
                it.technicien, it.priorite, it.statut
            ].join(" ").toLowerCase();

            return (!q || txt.includes(q))
                && (!tech || String(it.technicienId) === tech)
                && (!date || it.date >= date);
        });

        tableBody.innerHTML = filtre.map((it) => `
            <tr>
                <td><strong>${echapper(it.code)}</strong></td>
                <td>${echapper(it.equipement)}<small class="cell-sub">${echapper(it.lieu)}</small></td>
                <td>${echapper(it.technicien)}</td>
                <td>${formatDate(it.date)}</td>
                <td>${echapper(it.duree)} h</td>
                <td><span class="${classePriorite(it.priorite)}">${echapper(it.priorite)}</span></td>
                <td><span class="${classeStatut(it.statut)}">${echapper(it.statut)}</span></td>
            </tr>
        `).join("");

        countInfo.textContent = `${filtre.length} intervention(s)`;

        const notes = [];
        if (filtre.length === 0) {
            notes.push("Aucune intervention trouvée.");
        }

        const jours = planning.flatMap((l) => l.jours || []);
        const dep = jours.filter((j) => j.charge > 8).length;
        const ind = jours.filter((j) => j.indisponible).length;

        if (dep > 0) notes.push(`${dep} journée(s) > 8 h`);
        if (ind > 0) notes.push(`${ind} journée(s) d'indisponibilité`);

        stateBox.textContent = notes.join(" · ");
    }

    /* ---- 2. Génération optimisée (POST /api/planning/generer) ---- */
    async function genererProposition() {
        masquerMessages();
        propError.hidden = true;

        if (!optDate.value) {
            return afficherErreur("Veuillez choisir un jour à planifier.");
        }

        proposition = null;
        propAffectations = [];
        propNonAffectees = [];
        resultatsOptimisation.hidden = true;

        genererBtn.disabled = true;
        genererBtn.textContent = "Génération...";

        try {
            const data = await api.post(`${ENDPOINTS.planning}/generer`, {
                jour: optDate.value,
                avecRechercheLocale: optRechercheLocale.checked
            });

            if (!data || !Array.isArray(data.affectations) || !Array.isArray(data.nonAffectees)
                || !Array.isArray(data.chargesTechniciens) || !data.comparaison) {
                throw new Error("Format de proposition invalide.");
            }

            proposition = data;
            propAffectations = data.affectations.map((a) => ({ ...a }));
            propNonAffectees = data.nonAffectees.map((d) => ({ ...d }));

            resultatsOptimisation.hidden = false;
            afficherProposition();
            resultatsOptimisation.scrollIntoView({
                behavior: "smooth",
                block: "start"
            });
        } catch (err) {
            proposition = null;
            propAffectations = [];
            propNonAffectees = [];
            resultatsOptimisation.hidden = true;
            afficherErreur(err.message);
        } finally {
            genererBtn.disabled = false;
            genererBtn.textContent = "Générer une proposition";
        }
    }

    function afficherProposition() {
        if (!proposition) return;
        const mode = proposition.avecRechercheLocale ? "Glouton + recherche locale" : "Glouton seul";
        propMeta.textContent = `Journée du ${formatDate(proposition.jour)} · ${mode} · Valeur : ${proposition.valeurTotale}`;

        const c = proposition.comparaison;
        comparaisonGrid.innerHTML = `
            <div class="kpi kpi--violet">
                <span class="kpi-label">Ordre d'arrivée (FIFO)</span>
                <span class="kpi-value">${echapper(c.valeurOrdreArrivee)}</span>
                <span class="kpi-sub">${echapper(c.nbAffecteesOrdreArrivee)} affectée(s) · ${echapper(c.critiquesNonTraiteesOrdreArrivee)} critique(s) non traitée(s)</span>
            </div>
            <div class="kpi kpi--blue">
                <span class="kpi-label">Algorithme glouton</span>
                <span class="kpi-value">${echapper(c.valeurGlouton)}</span>
                <span class="kpi-sub">${echapper(c.nbAffecteesGlouton)} affectée(s) · ${echapper(c.critiquesNonTraiteesGlouton)} critique(s) non traitée(s)</span>
            </div>
            <div class="kpi kpi--green">
                <span class="kpi-label">Gain glouton vs arrivée</span>
                <span class="kpi-value">${signe(c.gainGlouton)}</span>
                <span class="kpi-sub">Total : ${signe(c.gainTotal)} (rech. locale : ${signe(c.gainRechercheLocale)})</span>
            </div>
            <div class="kpi kpi--red">
                <span class="kpi-label">Critiques non traitées</span>
                <span class="kpi-value">${echapper(c.critiquesNonTraiteesOptimisee)}</span>
                <span class="kpi-sub">${echapper(c.nbAffecteesOptimisee)} affectée(s) · ${echapper(c.nbNonAffecteesOptimisee)} en attente</span>
            </div>
        `;

        afficherCharges();
        afficherPropAffectations();
        afficherPropNonAffectees();
    }

    function afficherCharges() {
        const ajoutParTech = new Map();
        propAffectations.forEach((a) => {
            if (a.jour !== proposition.jour) return;
            const id = Number(a.technicienId);
            ajoutParTech.set(id, (ajoutParTech.get(id) || 0) + Number(a.duree));
        });

        chargesList.innerHTML = proposition.chargesTechniciens.map((c) => {
            const ajout = ajoutParTech.get(Number(c.technicienId)) || 0;
            const total = Number(c.chargeExistante) + ajout;
            const cap = Number(c.capacite) || 8;
            const pct = Math.min(100, Math.round((total / cap) * 100));
            const over = total > cap || (c.indisponible && ajout > 0);
            const cls = over ? "planning-fill over" : (c.indisponible ? "planning-fill off" : "planning-fill");
            const badges = (c.indisponible ? ' <span class="badge badge--warning">Indisponible</span>' : "")
                + (total > cap ? ' <span class="badge badge--danger">Dépassement</span>' : "");
            return `
                <div class="planning-charge">
                    <div class="planning-charge-head">
                        <strong>${echapper(c.prenom)}${badges}</strong>
                        <span class="${over ? "planning-warning" : "muted"}">
                            ${total} h / ${cap} h (${echapper(c.chargeExistante)} h exist. + ${ajout} h prop.)
                        </span>
                    </div>
                    <div class="planning-track"><div class="${cls}" style="width:${pct}%"></div></div>
                </div>
            `;
        }).join("");
    }

    function optionsTech(selectedId) {
        return proposition.chargesTechniciens.map((c) => {
            const sel = String(c.technicienId) === String(selectedId) ? "selected" : "";
            const disabled = c.indisponible && sel === "" ? "disabled" : "";
            return `<option value="${echapper(c.technicienId)}" ${sel} ${disabled}>${echapper(c.prenom + (c.indisponible ? " (indispo)" : ""))}</option>`;
        }).join("");
    }

    function afficherPropAffectations() {
        propAffCount.textContent = String(propAffectations.length);
        propAffEmpty.hidden = propAffectations.length > 0;
        propAffectationsBody.innerHTML = propAffectations.map((a, i) => `
            <tr>
                <td><strong>${echapper(a.code)}</strong></td>
                <td>${echapper(a.equipement)}<small class="cell-sub">${echapper(a.lieu)}</small></td>
                <td>${echapper(libelleCat(a.categorie))}</td>
                <td><span class="${classePriorite(a.priorite)}">${echapper(a.priorite)}</span></td>
                <td>${echapper(a.duree)} h</td>
                <td>${echapper(a.score)}</td>
                <td><select data-action="tech" data-index="${i}">${optionsTech(a.technicienId)}</select></td>
                <td><input type="date" data-action="jour" data-index="${i}" value="${echapper(a.jour)}" min="${echapper(proposition.jour)}" max="${echapper(proposition.jour)}"></td>
                <td class="col-actions"><button type="button" class="btn btn-sm btn-danger-ghost" data-action="retirer" data-index="${i}">Retirer</button></td>
            </tr>
        `).join("");
    }

    function afficherPropNonAffectees() {
        propNonAffCount.textContent = String(propNonAffectees.length);
        propNonAffEmpty.hidden = propNonAffectees.length > 0;
        const disponible = proposition.chargesTechniciens.some((c) => !c.indisponible);
        const disabled = disponible ? "" : "disabled";
        propNonAffecteesBody.innerHTML = propNonAffectees.map((d, i) => `
            <tr class="${d.critique ? "row-critique" : ""}">
                <td><strong>${echapper(d.code)}</strong></td>
                <td>${echapper(d.equipement)}<small class="cell-sub">${echapper(d.lieu)}</small></td>
                <td>${echapper(libelleCat(d.categorie))}</td>
                <td><span class="${classePriorite(d.priorite)}">${echapper(d.priorite)}</span></td>
                <td>${echapper(d.duree)} h</td>
                <td>${echapper(d.score)}</td>
                <td>${echapper(d.raison || "Non affectée")}</td>
                <td class="col-actions"><button type="button" class="btn btn-sm btn-ghost" data-action="ajouter" data-index="${i}" ${disabled}>Ajouter</button></td>
            </tr>
        `).join("");
    }

    propAffectationsBody.addEventListener("change", (e) => {
        const i = Number(e.target.dataset.index);
        if (!propAffectations[i] || !proposition) return;
        propError.hidden = true;
        if (e.target.dataset.action === "tech") {
            const techId = Number(e.target.value);
            const tech = proposition.chargesTechniciens.find((c) => Number(c.technicienId) === techId);
            propAffectations[i].technicienId = techId;
            propAffectations[i].technicien = tech ? tech.prenom : "";
        } else if (e.target.dataset.action === "jour") {
            if (e.target.value !== proposition.jour) {
                e.target.value = proposition.jour;
                afficherMsg(propError, "La proposition est limitée à la journée sélectionnée.");
            }
            propAffectations[i].jour = proposition.jour;
        }
        afficherCharges();
    });

    propAffectationsBody.addEventListener("click", (e) => {
        const btn = e.target.closest("[data-action='retirer']");
        if (!btn) return;
        const [retiree] = propAffectations.splice(Number(btn.dataset.index), 1);
        if (retiree) {
            propNonAffectees.push({
                ...retiree,
                critique: String(retiree.priorite).toUpperCase() === "CRITIQUE",
                raison: "Retirée manuellement de la proposition"
            });
        }
        propError.hidden = true;
        afficherCharges();
        afficherPropAffectations();
        afficherPropNonAffectees();
    });

    propNonAffecteesBody.addEventListener("click", (e) => {
        const btn = e.target.closest("[data-action='ajouter']");
        if (!btn || !proposition) return;

        const index = Number(btn.dataset.index);
        const ajoutee = propNonAffectees[index];
        if (!ajoutee) return;

        const tech = proposition.chargesTechniciens.find((c) => {
            if (c.indisponible) return false;
            const chargeAjoutee = propAffectations
                .filter((a) => Number(a.technicienId) === Number(c.technicienId)
                    && a.jour === proposition.jour)
                .reduce((total, a) => total + Number(a.duree), 0);
            return Number(c.chargeExistante) + chargeAjoutee + Number(ajoutee.duree)
                <= Number(c.capacite || 8);
        });

        if (!tech) {
            return afficherMsg(propError, "Aucun technicien disponible avec une capacité suffisante.");
        }

        propNonAffectees.splice(index, 1);
        propAffectations.push({
            ...ajoutee,
            technicienId: tech.technicienId,
            technicien: tech.prenom,
            jour: proposition.jour
        });

        propError.hidden = true;
        afficherCharges();
        afficherPropAffectations();
        afficherPropNonAffectees();
    });

    function annulerProposition() {
        proposition = null;
        propAffectations = [];
        propNonAffectees = [];
        propError.hidden = true;
        resultatsOptimisation.hidden = true;
    }

    async function validerProposition() {
        if (!proposition) return;
        propError.hidden = true;
        if (!propAffectations.length) return afficherMsg(propError, "Aucune affectation à valider.");

        const affectations = propAffectations.map((a) => ({
            demandeId: Number(a.demandeId),
            technicienId: Number(a.technicienId),
            jour: a.jour
        }));
        if (affectations.some((a) => !a.demandeId || !a.technicienId || !a.jour)) {
            return afficherMsg(propError, "Chaque affectation doit avoir une demande, un technicien et une date.");
        }

        validerPropBtn.disabled = true;
        validerPropBtn.textContent = "Validation...";
        try {
            const jourValide = proposition.jour;
            const res = await api.post(`${ENDPOINTS.planning}/valider`, { affectations });
            const nb = Array.isArray(res) ? res.length : affectations.length;
            annulerProposition();
            afficherSucces(`${nb} affectation(s) validée(s) et enregistrée(s).`);
            dateFilter.value = jourValide;
            await chargerPlanning();
        } catch (err) {
            afficherMsg(propError, err.message);
        } finally {
            validerPropBtn.disabled = false;
            validerPropBtn.textContent = "Valider et enregistrer";
        }
    }

    /* ---- 3. Affectation manuelle (POST /api/planning/affectations) ---- */
    async function ouvrirModal() {
        masquerMessages();
        if (!techniciens.length) {
            return afficherErreur("Aucun technicien disponible. Impossible de réaliser une affectation.");
        }
        [demandeError, technicienError, dateError, formError].forEach((el) => { el.hidden = true; el.textContent = ""; });
        technicienSelect.innerHTML = '<option value="">Choisir un technicien</option>'
            + techniciens.map((t) => `<option value="${echapper(t.id)}">${echapper(t.prenom)}</option>`).join("");
        try {
            const data = await api.get(ENDPOINTS.demandes);
            const ouvertes = (Array.isArray(data) ? data : []).filter((d) => String(d.statut ?? "").toUpperCase() === "OUVERTE");
            demandeSelect.innerHTML = '<option value="">Choisir une demande</option>'
                + ouvertes.map((d) => {
                    const details = [
                        libelleCat(d.categorie),
                        d.priorite,
                        d.dureeEstimee != null ? `${d.dureeEstimee} h` : null
                    ].filter(Boolean).join(" · ");
                    return `<option value="${echapper(d.id)}">${echapper(d.code || "#" + d.id)} — ${echapper(d.equipement || "Équipement")}${details ? ` (${echapper(details)})` : ""}</option>`;
                }).join("");
            datePlanifiee.value = dateFilter.value || aujourdHui;
            if (affecterDialog.showModal) affecterDialog.showModal();
        } catch (err) {
            afficherErreur("Impossible de charger les demandes : " + err.message);
        }
    }

    affecterForm.addEventListener("submit", async (e) => {
        e.preventDefault();
        [demandeError, technicienError, dateError, formError].forEach((el) => { el.hidden = true; });
        let ok = true;
        if (!demandeSelect.value) { afficherMsg(demandeError, "Choisis une demande."); ok = false; }
        if (!technicienSelect.value) { afficherMsg(technicienError, "Choisis un technicien."); ok = false; }
        if (!datePlanifiee.value) { afficherMsg(dateError, "Choisis une date."); ok = false; }
        if (!ok) return;

        confirmBtn.disabled = true;
        confirmBtn.textContent = "Affectation...";
        try {
            await api.post(`${ENDPOINTS.planning}/affectations`, {
                demandeId: Number(demandeSelect.value),
                technicienId: Number(technicienSelect.value),
                jour: datePlanifiee.value
            });
            affecterDialog.close();
            affecterForm.reset();
            datePlanifiee.value = dateFilter.value || aujourdHui;
            afficherSucces("Demande affectée avec succès.");
            await chargerPlanning();
        } catch (err) {
            afficherMsg(formError, err.message);
        } finally {
            confirmBtn.disabled = false;
            confirmBtn.textContent = "Confirmer l'affectation";
        }
    });

    affecterBtn.addEventListener("click", ouvrirModal);
    genererBtn.addEventListener("click", genererProposition);
    annulerPropBtn.addEventListener("click", annulerProposition);
    validerPropBtn.addEventListener("click", validerProposition);
    affecterDialog.querySelectorAll("[data-close]").forEach((b) => b.addEventListener("click", () => affecterDialog.close()));
    affecterDialog.addEventListener("click", (e) => { if (e.target === affecterDialog) affecterDialog.close(); });
    searchInput.addEventListener("input", afficherPlanning);
    technicienFilter.addEventListener("change", afficherPlanning);
    dateFilter.addEventListener("change", () => {
        if (dateFilter.value && !proposition) {
            optDate.value = dateFilter.value;
        }
        chargerPlanning();
    });

    chargerPlanning();
});