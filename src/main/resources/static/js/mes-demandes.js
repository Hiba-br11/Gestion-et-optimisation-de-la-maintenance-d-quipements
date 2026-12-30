
"use strict";

document.addEventListener("DOMContentLoaded", () => {
    const API = "/api/demandes";

    const recherche = document.getElementById("recherche");
    const filtreStatut = document.getElementById("filtreStatut");
    const tableau = document.getElementById("tableDemandes");
    const message = document.getElementById("message");

    const total = document.getElementById("total");
    const ouvertes = document.getElementById("ouvertes");
    const encours = document.getElementById("encours");
    const terminees = document.getElementById("terminees");

    let demandes = [];

    function normaliser(statut) {
        return String(statut ?? "")
            .trim()
            .toUpperCase()
            .replaceAll("É", "E")
            .replaceAll("È", "E");
    }

    function echapper(valeur) {
        return String(valeur ?? "").replace(/[&<>"']/g, caractere => ({
            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#039;"
        })[caractere]);
    }

    function libelleStatut(statut) {
        const libelles = {
            OUVERTE: "Ouverte",
            ASSIGNEE: "Assignée",
            EN_COURS: "En cours",
            TERMINEE: "Terminée",
            ANNULEE: "Annulée"
        };

        return libelles[normaliser(statut)] || "Non défini";
    }

    function classeStatut(statut) {
        const classes = {
            OUVERTE: "ouverte",
            ASSIGNEE: "assignee",
            EN_COURS: "en-cours",
            TERMINEE: "terminee",
            ANNULEE: "annulee"
        };

        return classes[normaliser(statut)] || "inconnu";
    }

    function formaterDate(date) {
        if (!date) return "—";

        const valeur = String(date).slice(0, 10);
        const morceaux = valeur.split("-");

        if (morceaux.length !== 3) return valeur;

        return `${morceaux[2]}/${morceaux[1]}/${morceaux[0]}`;
    }

    function actualiserStatistiques() {
        total.textContent = demandes.length;

        // Une demande ouverte ou assignée reste une demande active.
        ouvertes.textContent = demandes.filter(d => {
            const statut = normaliser(d.statut);
            return statut === "OUVERTE" || statut === "ASSIGNEE";
        }).length;

        encours.textContent = demandes.filter(
            d => normaliser(d.statut) === "EN_COURS"
        ).length;

        terminees.textContent = demandes.filter(
            d => normaliser(d.statut) === "TERMINEE"
        ).length;
    }

    function afficherDemandes() {
        const terme = recherche.value.trim().toLowerCase();
        const filtre = normaliser(filtreStatut.value);

        const resultat = demandes.filter(d => {
            const texte = [
                d.code,
                d.id,
                d.equipement,
                d.categorie,
                d.priorite,
                d.statut
            ].join(" ").toLowerCase();

            return texte.includes(terme)
                && (!filtre || normaliser(d.statut) === filtre);
        });

        tableau.innerHTML = "";

        if (resultat.length === 0) {
            tableau.innerHTML = `
                <tr>
                    <td colspan="7" class="empty-cell">
                        Aucune demande trouvée.
                    </td>
                </tr>`;
            return;
        }

        resultat.forEach(d => {
            const statut = normaliser(d.statut);

            const peutAnnuler =
                statut === "OUVERTE" || statut === "ASSIGNEE";

            const identifiant = d.id;

            const ligne = document.createElement("tr");

            ligne.innerHTML = `
                <td>${echapper(d.code || "D" + identifiant)}</td>
                <td>${echapper(d.equipement || "—")}</td>
                <td>${echapper(d.categorie || "—")}</td>
                <td>${echapper(d.priorite || "—")}</td>
                <td>${formaterDate(d.dateSignalement)}</td>
                <td>
                    <span class="badge-statut ${classeStatut(statut)}">
                        ${libelleStatut(statut)}
                    </span>
                </td>
                <td>
                    ${peutAnnuler
                        ? `<button type="button"
                            class="btn-annuler"
                            data-id="${echapper(identifiant)}">
                            Annuler
                           </button>`
                        : "—"}
                </td>
            `;

            tableau.appendChild(ligne);
        });
    }

    async function chargerDemandes() {
        message.textContent = "Chargement des demandes...";

        try {
            const reponse = await fetch(API, {
                method: "GET",
                headers: { "Accept": "application/json" }
            });

            if (!reponse.ok) {
                throw new Error("Erreur HTTP " + reponse.status);
            }

            const donnees = await reponse.json();

            if (!Array.isArray(donnees)) {
                throw new Error("Format des demandes invalide.");
            }

            demandes = donnees;

            actualiserStatistiques();
            afficherDemandes();

            message.textContent = "";
        } catch (erreur) {
            console.error("Erreur de chargement :", erreur);
            message.textContent =
                "Impossible de charger les demandes. Réessayez.";
        }
    }

    async function annulerDemande(id) {
        if (!confirm("Voulez-vous vraiment annuler cette demande ?")) {
            return;
        }

        try {
            const reponse = await fetch(`${API}/${id}/annuler`, {
                method: "POST",
                headers: { "Accept": "application/json" }
            });

            if (!reponse.ok) {
                const detail = await reponse.text();
                throw new Error(detail || "Erreur HTTP " + reponse.status);
            }

            await chargerDemandes();
            alert("La demande a été annulée avec succès.");
        } catch (erreur) {
            console.error("Erreur d'annulation :", erreur);
            alert("Impossible d'annuler cette demande : " + erreur.message);
        }
    }

    recherche.addEventListener("input", afficherDemandes);
    filtreStatut.addEventListener("change", afficherDemandes);

    tableau.addEventListener("click", event => {
        const bouton = event.target.closest(".btn-annuler");

        if (bouton) {
            annulerDemande(bouton.dataset.id);
        }
    });

    // Les fonctions restent accessibles aux onclick présents dans le HTML.
    window.afficherDemandes = afficherDemandes;
    window.chargerDemandes = chargerDemandes;

    chargerDemandes();
});
