
// demandes.js

document.addEventListener("DOMContentLoaded", () => {

    const $ = id => document.getElementById(id);

    const API = "/api/demandes";
    const API_EQUIPEMENTS = "/api/equipements";

    let demandes = [];
    let demandeSelectionnee = null;

    // =====================================
    // 1. COMMUNICATION AVEC LE BACKEND
    // =====================================

    async function requete(url, options = {}) {

        const response = await fetch(url, {
            credentials: "same-origin",
            ...options,
            headers: {
                "Content-Type": "application/json",
                ...options.headers
            }
        });

        const contenu = await response.text();

        let data = null;

        if (contenu) {
            try {
                data = JSON.parse(contenu);
            } catch {
                data = contenu;
            }
        }

        if (!response.ok) {
            throw new Error(
                data?.message ||
                `Erreur HTTP ${response.status}`
            );
        }

        return data;
    }

    // =====================================
    // 2. FONCTIONS UTILITAIRES
    // =====================================

    function dateLocale() {

        const date = new Date();

        const annee = date.getFullYear();
        const mois = String(
            date.getMonth() + 1
        ).padStart(2, "0");

        const jour = String(
            date.getDate()
        ).padStart(2, "0");

        return `${annee}-${mois}-${jour}`;
    }

    function formaterDate(date) {

        if (!date) return "—";

        const [annee, mois, jour] =
            date.split("-");

        return `${jour}/${mois}/${annee}`;
    }

    function echapper(valeur) {

        const div = document.createElement("div");

        div.textContent = valeur ?? "";

        return div.innerHTML;
    }

    function libelle(valeur) {

        const labels = {

            OUVERTE: "Ouverte",
            ASSIGNEE: "Assignée",
            EN_COURS: "En cours",
            TERMINEE: "Terminée",
            ANNULEE: "Annulée",

            RESEAU: "Réseau",
            MATERIEL: "Matériel",
            LOGICIEL: "Logiciel",

            CRITIQUE: "Critique",
            HAUTE: "Haute",
            NORMALE: "Normale",
            BASSE: "Basse"
        };

        return labels[valeur] || valeur || "—";
    }

    function afficherErreur(message) {

        $("banner").textContent = message;
        $("banner").hidden = false;
    }

    function afficherSucces(message) {

        $("banner").hidden = true;

        $("flash").textContent = message;
        $("flash").hidden = false;

        setTimeout(() => {
            $("flash").hidden = true;
        }, 3000);
    }

    // =====================================
    // 3. CHARGER LES DEMANDES
    // GET /api/demandes
    // =====================================

    async function chargerDemandes() {

        try {

            $("banner").hidden = true;

            demandes = await requete(API);

            afficherDemandes();

        } catch (error) {

            afficherErreur(
                "Impossible de charger les demandes : "
                + error.message
            );
        }
    }

    // =====================================
    // 4. AFFICHER LES DEMANDES
    // =====================================

    function afficherDemandes() {

        const recherche = $("searchInput")
            .value.trim().toLowerCase();

        const statut = $("statutFilter").value;

        const priorite = $("prioriteFilter").value;

        const categorie = $("categorieFilter").value;

        const resultat = demandes.filter(d => {

            const texte = [
                d.code,
                d.equipement,
                d.categorie,
                d.priorite,
                d.statut
            ].join(" ").toLowerCase();

            return (
                texte.includes(recherche) &&
                (!statut || d.statut === statut) &&
                (!priorite || d.priorite === priorite) &&
                (!categorie || d.categorie === categorie)
            );
        });

        $("tableBody").innerHTML = "";

        $("countInfo").textContent =
            `${resultat.length} demande(s)`;

        $("stateBox").textContent = "";

        if (resultat.length === 0) {

            $("stateBox").textContent =
                "Aucune demande trouvée.";

            return;
        }

        resultat.forEach(d => {

            const tr = document.createElement("tr");

            let actions = "";

            // Annuler une demande ouverte ou assignée

            if (
                d.statut === "OUVERTE" ||
                d.statut === "ASSIGNEE"
            ) {

                actions += `
                    <button type="button"
                            class="btn btn-danger"
                            data-action="annuler">
                        Annuler
                    </button>
                `;
            }

            // Démarrer une intervention

            if (d.statut === "ASSIGNEE") {

                actions += `
                    <button type="button"
                            class="btn btn-primary"
                            data-action="demarrer">
                        Démarrer
                    </button>
                `;
            }

            // Terminer une intervention

            if (d.statut === "EN_COURS") {

                actions += `
                    <button type="button"
                            class="btn btn-primary"
                            data-action="terminer">
                        Terminer
                    </button>
                `;
            }

            tr.innerHTML = `

                <td>${echapper(d.code)}</td>

                <td>${echapper(d.equipement)}</td>

                <td>—</td>

                <td>—</td>

                <td>${echapper(libelle(d.categorie))}</td>

                <td>${echapper(libelle(d.priorite))}</td>

                <td>${echapper(d.dureeEstimee)} h</td>

                <td>${formaterDate(d.dateSignalement)}</td>

                <td>${echapper(libelle(d.statut))}</td>

                <td class="col-actions">
                    ${actions || "—"}
                </td>
            `;

            tr.querySelectorAll("[data-action]")
                .forEach(btn => {

                    btn.addEventListener("click", () => {

                        const action = btn.dataset.action;

                        if (action === "annuler") {
                            ouvrirAnnuler(d);
                        }

                        if (action === "demarrer") {
                            demarrerDemande(d, btn);
                        }

                        if (action === "terminer") {
                            ouvrirTerminer(d);
                        }
                    });
                });

            $("tableBody").appendChild(tr);
        });
    }

    // =====================================
    // 5. RECHERCHE ET FILTRAGE
    // =====================================

    $("searchInput").addEventListener(
        "input", afficherDemandes
    );

    $("statutFilter").addEventListener(
        "change", afficherDemandes
    );

    $("prioriteFilter").addEventListener(
        "change", afficherDemandes
    );

    $("categorieFilter").addEventListener(
        "change", afficherDemandes
    );

    // =====================================
    // 6. CHARGER LES EQUIPEMENTS
    // =====================================

    async function chargerEquipements() {

        const select = $("equipementId");

        select.innerHTML = `
            <option value="">
                Choisir un équipement
            </option>
        `;

        const equipements =
            await requete(API_EQUIPEMENTS);

        equipements.forEach(eq => {

            const option =
                document.createElement("option");

            option.value = eq.id;

            option.textContent = eq.designation;

            select.appendChild(option);
        });
    }

    // =====================================
    // 7. OUVRIR LE FORMULAIRE D'AJOUT
    // =====================================

    $("addBtn").addEventListener("click", async () => {

        $("demandeForm").reset();

        $("formError").hidden = true;

        [
            "equipementError",
            "categorieError",
            "prioriteError",
            "dureeError"
        ].forEach(id => {

            $(id).hidden = true;
        });

        $("formDialog").showModal();

        $("saveBtn").disabled = true;

        try {

            await chargerEquipements();

        } catch (error) {

            $("formError").textContent =
                "Impossible de charger les équipements.";

            $("formError").hidden = false;

        } finally {

            $("saveBtn").disabled = false;
        }
    });

    // =====================================
    // 8. AJOUTER UNE DEMANDE
    // POST /api/demandes
    // =====================================

    $("demandeForm").addEventListener(
        "submit", async event => {

        event.preventDefault();

        $("formError").hidden = true;

        const equipementId =
            $("equipementId").value;

        const categorie =
            $("categorie").value;

        const priorite =
            $("priorite").value;

        const duree =
            Number($("dureeEstimee").value);

        let valide = true;

        function verifier(id, condition, message) {

            $(id).hidden = condition;

            if (!condition) {

                $(id).textContent = message;

                valide = false;
            }
        }

        verifier(
            "equipementError",
            !!equipementId,
            "Choisir un équipement."
        );

        verifier(
            "categorieError",
            !!categorie,
            "Choisir une catégorie."
        );

        verifier(
            "prioriteError",
            !!priorite,
            "Choisir une priorité."
        );

        verifier(
            "dureeError",
            Number.isInteger(duree) &&
            duree >= 1 && duree <= 8,
            "Saisir une durée entière entre 1 et 8 heures."
        );

        if (!valide) return;

        const nouvelleDemande = {

            equipementId: Number(equipementId),

            categorie: categorie,

            priorite: priorite,

            dureeEstimee: duree,

            dateSignalement: dateLocale()
        };

        $("saveBtn").disabled = true;

        try {

            await requete(API, {

                method: "POST",

                body: JSON.stringify(nouvelleDemande)
            });

            $("formDialog").close();

            afficherSucces(
                "Demande ajoutée avec succès."
            );

            await chargerDemandes();

        } catch (error) {

            $("formError").textContent =
                error.message;

            $("formError").hidden = false;

        } finally {

            $("saveBtn").disabled = false;
        }
    });

    // =====================================
    // 9. DEMARRER UNE INTERVENTION
    // POST /api/demandes/{id}/demarrer
    // =====================================

    async function demarrerDemande(d, bouton) {

        bouton.disabled = true;

        try {

            await requete(
                `${API}/${d.id}/demarrer`,
                {
                    method: "POST"
                }
            );

            afficherSucces(
                "Intervention démarrée."
            );

            await chargerDemandes();

        } catch (error) {

            afficherErreur(error.message);

        } finally {

            bouton.disabled = false;
        }
    }

    // =====================================
    // 10. OUVRIR LE FORMULAIRE DE FIN
    // =====================================

    function ouvrirTerminer(d) {

        demandeSelectionnee = d;

        $("terminerForm").reset();

        $("terminerError").hidden = true;

        $("terminerDialog").showModal();
    }

    // =====================================
    // 11. TERMINER UNE INTERVENTION
    // POST /api/demandes/{id}/terminer
    // =====================================

    $("terminerForm").addEventListener(
        "submit", async event => {

        event.preventDefault();

        const cause =
            $("causePanne").value.trim();

        const action =
            $("actionRealisee").value.trim();

        const duree =
            Number($("dureeReelle").value);

        if (
            !cause ||
            !action ||
            !Number.isInteger(duree) ||
            duree <= 0
        ) {

            $("terminerError").textContent =
                "Remplir tous les champs avec une durée entière positive.";

            $("terminerError").hidden = false;

            return;
        }

        const rapport = {

            cause: cause,

            action: action,

            dureeReelle: duree,

            dateFin: dateLocale()
        };

        $("confirmTerminerBtn").disabled = true;

        try {

            await requete(
                `${API}/${demandeSelectionnee.id}/terminer`,
                {
                    method: "POST",
                    body: JSON.stringify(rapport)
                }
            );

            $("terminerDialog").close();

            afficherSucces(
                "Intervention terminée avec succès."
            );

            await chargerDemandes();

        } catch (error) {

            $("terminerError").textContent =
                error.message;

            $("terminerError").hidden = false;

        } finally {

            $("confirmTerminerBtn").disabled = false;
        }
    });

    // =====================================
    // 12. OUVRIR LA CONFIRMATION
    // D'ANNULATION
    // =====================================

    function ouvrirAnnuler(d) {

        demandeSelectionnee = d;

        $("annulerText").textContent =
            `Voulez-vous annuler la demande ${d.code} ?`;

        $("annulerError").hidden = true;

        $("annulerDialog").showModal();
    }

    // =====================================
    // 13. ANNULER UNE DEMANDE
    // POST /api/demandes/{id}/annuler
    // =====================================

    $("confirmAnnulerBtn").addEventListener(
        "click", async () => {

        $("confirmAnnulerBtn").disabled = true;

        try {

            await requete(
                `${API}/${demandeSelectionnee.id}/annuler`,
                {
                    method: "POST"
                }
            );

            $("annulerDialog").close();

            afficherSucces(
                "Demande annulée avec succès."
            );

            await chargerDemandes();

        } catch (error) {

            $("annulerError").textContent =
                error.message;

            $("annulerError").hidden = false;

        } finally {

            $("confirmAnnulerBtn").disabled = false;
        }
    });

    // =====================================
    // 14. FERMER LES FENETRES
    // =====================================

    document.querySelectorAll("[data-close]")
        .forEach(btn => {

            btn.addEventListener("click", () => {

                btn.closest("dialog").close();
            });
        });

    // =====================================
    // 15. INITIALISATION
    // =====================================

    chargerDemandes();

});
