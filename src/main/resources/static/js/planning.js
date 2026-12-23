
"use strict";

/*
 * Gestion du planning des interventions.
 * Backend : PlanningController
 * GET  /api/planning?debut=YYYY-MM-DD&nbJours=31
 * POST /api/planning/affectations
 */

document.addEventListener("DOMContentLoaded", () => {

    const $ = (id) => document.getElementById(id);

    const tableBody = $("tableBody");
    const searchInput = $("searchInput");
    const technicienFilter = $("technicienFilter");
    const dateFilter = $("dateFilter");
    const countInfo = $("countInfo");
    const stateBox = $("stateBox");

    const banner = $("banner");
    const flash = $("flash");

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

    let planning = [];
    let techniciens = [];
    let demandesDisponibles = [];
    let interventions = [];

    const aujourdHui = new Date();
    const dateLocale = (date) => {
        const d = new Date(date);
        return new Date(d.getTime() - d.getTimezoneOffset() * 60000)
            .toISOString().slice(0, 10);
    };

    const debutPlanning = dateLocale(aujourdHui);

    dateFilter.value = debutPlanning;
    datePlanifiee.min = debutPlanning;
    datePlanifiee.value = debutPlanning;

    function afficherMessage(element, message) {
        element.textContent = message;
        element.hidden = false;
    }

    function masquerMessages() {
        banner.hidden = true;
        flash.hidden = true;
    }

    function afficherErreur(message) {
        afficherMessage(banner, message);
    }

    function afficherSucces(message) {
        afficherMessage(flash, message);
        setTimeout(() => {
            flash.hidden = true;
        }, 4000);
    }

    function echapper(value) {
        return String(value ?? "").replace(/[&<>"']/g, (char) => ({
            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#039;"
        })[char]);
    }

    function formatDate(date) {
        if (!date) return "—";

        return new Date(date + "T00:00:00")
            .toLocaleDateString("fr-FR");
    }

    function classePriorite(priorite) {
        const valeur = String(priorite ?? "").toUpperCase();

        if (valeur === "CRITIQUE") {
            return "badge badge--danger";
        }

        if (valeur === "HAUTE") {
            return "badge badge--warning";
        }

        if (valeur === "NORMALE") {
            return "badge badge--info";
        }

        return "badge";
    }

    function classeStatut(statut) {
        const valeur = String(statut ?? "").toUpperCase();

        if (valeur === "TERMINEE") return "badge badge--success";
        if (valeur === "ANNULEE") return "badge badge--danger";
        if (valeur === "EN_COURS") return "badge badge--warning";

        return "badge badge--info";
    }

    function obtenirMessageErreur(error) {
        return error?.message || "Une erreur est survenue.";
    }

    /*
     * Appels API.
     * Utilise api.js si sa fonction api() est disponible.
     */
    async function requete(url, options = {}) {
        if (typeof api === "function") {
            return api(url, options);
        }

        const response = await fetch(url, {
            credentials: "same-origin",
            headers: {
                "Content-Type": "application/json",
                ...(options.headers || {})
            },
            ...options
        });

        if (!response.ok) {
            let message = "Erreur serveur.";

            try {
                const data = await response.json();
                message = data.message || data.error || message;
            } catch (_) {
                message = response.statusText || message;
            }

            throw new Error(message);
        }

        if (response.status === 204) return null;

        return response.json();
    }

    function extraireInterventions() {
        interventions = [];

        planning.forEach((ligne) => {
            (ligne.jours || []).forEach((jour) => {
                (jour.interventions || []).forEach((intervention) => {
                    interventions.push({
                        ...intervention,
                        technicienId: ligne.technicienId,
                        technicien: ligne.prenom,
                        date: jour.date,
                        indisponible: jour.indisponible,
                        charge: jour.charge
                    });
                });
            });
        });
    }

    async function chargerPlanning() {
        masquerMessages();

        tableBody.innerHTML = "";
        stateBox.textContent = "Chargement du planning...";

        const debut = dateFilter.value || debutPlanning;

        try {
            const url = `/api/planning?debut=${encodeURIComponent(debut)}&nbJours=31`;

            planning = await requete(url);

            if (!Array.isArray(planning)) {
                throw new Error("Format de planning invalide.");
            }

            techniciens = planning.map((ligne) => ({
                id: ligne.technicienId,
                prenom: ligne.prenom
            }));

            extraireInterventions();
            remplirFiltreTechniciens();
            afficherPlanning();

        } catch (error) {
            stateBox.textContent = "";
            afficherErreur(obtenirMessageErreur(error));
        }
    }

    function remplirFiltreTechniciens() {
        const ancienneValeur = technicienFilter.value;

        technicienFilter.innerHTML =
            '<option value="">Tous les techniciens</option>';

        techniciens.forEach((technicien) => {
            const option = document.createElement("option");
            option.value = technicien.id;
            option.textContent = technicien.prenom;
            technicienFilter.appendChild(option);
        });

        if (techniciens.some(t => String(t.id) === ancienneValeur)) {
            technicienFilter.value = ancienneValeur;
        }
    }

    function afficherPlanning() {
        const recherche = searchInput.value.trim().toLowerCase();
        const filtreTechnicien = technicienFilter.value;
        const filtreDate = dateFilter.value;

        const resultat = interventions.filter((item) => {
            const texte = [
                item.code,
                item.equipement,
                item.lieu,
                item.technicien,
                item.priorite,
                item.statut
            ].join(" ").toLowerCase();

            return (!recherche || texte.includes(recherche))
                && (!filtreTechnicien ||
                    String(item.technicienId) === filtreTechnicien)
                && (!filtreDate || item.date === filtreDate);
        });

        tableBody.innerHTML = "";

        resultat.forEach((item) => {
            const tr = document.createElement("tr");

            tr.innerHTML = `
                <td><strong>${echapper(item.code)}</strong></td>
                <td>
                    ${echapper(item.equipement)}
                    <small>${echapper(item.lieu)}</small>
                </td>
                <td>${echapper(item.technicien)}</td>
                <td>${formatDate(item.date)}</td>
                <td>${echapper(item.duree)} h</td>
                <td>
                    <span class="${classePriorite(item.priorite)}">
                        ${echapper(item.priorite)}
                    </span>
                </td>
                <td>
                    <span class="${classeStatut(item.statut)}">
                        ${echapper(item.statut)}
                    </span>
                </td>
            `;

            tableBody.appendChild(tr);
        });

        countInfo.textContent =
            `${resultat.length} intervention(s)`;

        stateBox.textContent = resultat.length === 0
            ? "Aucune intervention trouvée."
            : "";

        afficherCharge();
    }

    function afficherCharge() {
        // Charge journalière par technicien.
        const charges = [];

        planning.forEach((ligne) => {
            (ligne.jours || []).forEach((jour) => {
                charges.push({
                    technicien: ligne.prenom,
                    date: jour.date,
                    charge: jour.charge,
                    indisponible: jour.indisponible
                });
            });
        });

        const depassements = charges.filter(
            (jour) => jour.charge > 8
        );

        const indisponibilites = charges.filter(
            (jour) => jour.indisponible
        );

        if (depassements.length > 0 || indisponibilites.length > 0) {
            const details = [];

            if (depassements.length > 0) {
                details.push(
                    `${depassements.length} journée(s) avec une charge supérieure à 8 h`
                );
            }

            if (indisponibilites.length > 0) {
                details.push(
                    `${indisponibilites.length} journée(s) d'indisponibilité`
                );
            }

            stateBox.textContent = details.join(" · ");
        }
    }

    async function chargerDemandesDisponibles() {
        /*
         * La route exacte de récupération des demandes ouvertes
         * doit être confirmée dans DemandeController.
         */
        try {
            const data = await requete("/api/demandes");

            if (!Array.isArray(data)) {
                throw new Error("Format des demandes invalide.");
            }

            demandesDisponibles = data.filter((d) => {
                const statut = String(d.statut ?? "").toUpperCase();

                return statut === "OUVERTE";
            });

            remplirDemandes();

        } catch (error) {
            afficherErreur(
                "Impossible de charger les demandes : " +
                obtenirMessageErreur(error)
            );
        }
    }

    function remplirDemandes() {
        demandeSelect.innerHTML =
            '<option value="">Choisir une demande</option>';

        demandesDisponibles.forEach((demande) => {
            const option = document.createElement("option");

            option.value = demande.id;
            option.textContent =
                `${demande.code || "Demande #" + demande.id} — ` +
                `${demande.equipement || "Équipement"}`;

            demandeSelect.appendChild(option);
        });
    }

    function remplirTechniciensModal() {
        technicienSelect.innerHTML =
            '<option value="">Choisir un technicien</option>';

        techniciens.forEach((technicien) => {
            const option = document.createElement("option");

            option.value = technicien.id;
            option.textContent = technicien.prenom;

            technicienSelect.appendChild(option);
        });
    }

    function nettoyerErreursFormulaire() {
        [demandeError, technicienError, dateError, formError]
            .forEach((element) => {
                element.hidden = true;
                element.textContent = "";
            });
    }

    function validerFormulaire() {
        nettoyerErreursFormulaire();

        let valide = true;

        if (!demandeSelect.value) {
            afficherMessage(demandeError, "Choisis une demande.");
            valide = false;
        }

        if (!technicienSelect.value) {
            afficherMessage(technicienError, "Choisis un technicien.");
            valide = false;
        }

        if (!datePlanifiee.value) {
            afficherMessage(dateError, "Choisis une date.");
            valide = false;
        }

        return valide;
    }

    async function ouvrirModal() {
        masquerMessages();
        nettoyerErreursFormulaire();

        remplirTechniciensModal();

        await chargerDemandesDisponibles();

        if (affecterDialog.showModal) {
            affecterDialog.showModal();
        }
    }

    affecterBtn.addEventListener("click", ouvrirModal);

    affecterDialog.querySelectorAll("[data-close]").forEach((button) => {
        button.addEventListener("click", () => {
            affecterDialog.close();
        });
    });

    affecterDialog.addEventListener("click", (event) => {
        if (event.target === affecterDialog) {
            affecterDialog.close();
        }
    });

    affecterForm.addEventListener("submit", async (event) => {
        event.preventDefault();

        if (!validerFormulaire()) return;

        confirmBtn.disabled = true;
        confirmBtn.textContent = "Affectation...";

        try {
            const payload = {
                demandeId: Number(demandeSelect.value),
                technicienId: Number(technicienSelect.value),
                jour: datePlanifiee.value
            };

            await requete("/api/planning/affectations", {
                method: "POST",
                body: JSON.stringify(payload)
            });

            affecterDialog.close();
            affecterForm.reset();

            afficherSucces("Demande affectée avec succès.");

            await chargerPlanning();

        } catch (error) {
            afficherMessage(formError, obtenirMessageErreur(error));
        } finally {
            confirmBtn.disabled = false;
            confirmBtn.textContent = "Confirmer l'affectation";
        }
    });

    searchInput.addEventListener("input", afficherPlanning);
    technicienFilter.addEventListener("change", afficherPlanning);
    dateFilter.addEventListener("change", chargerPlanning);

    // Initialisation
    chargerPlanning();

});
