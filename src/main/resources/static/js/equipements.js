"use strict";

(function () {

    /* ============================================================
     * FORMAT DE DONNÉES ATTENDU (à valider avec le backend, personne 3)
     *   GET    /api/equipements        -> [ { id, designation, lieu } ]
     *   POST   /api/equipements        <- { designation, lieu }
     *   PUT    /api/equipements/{id}   <- { designation, lieu }
     *   DELETE /api/equipements/{id}
     * Erreurs : 400 (données invalides), 409 (suppression refusée par une règle),
     * avec un champ "message" dans le JSON si possible.
     * Si le backend renvoie une autre forme, on modifie seulement normaliser().
     * ============================================================ */

    const $ = (id) => document.getElementById(id);

    let equipements = [];
    let enEdition = null;     // équipement en cours de modification (null = ajout)
    let aSupprimer = null;    // équipement dont la suppression est demandée
    let minuterieMessage = null;

    // ---- Outils ----
    function el(tag, classe, texte) {
        const e = document.createElement(tag);
        if (classe) e.className = classe;
        if (texte !== undefined) e.textContent = texte;
        return e;
    }

    function simplifier(texte) {
        return String(texte).normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase();
    }

    function normaliser(e) {
        return {
            id: e.id,
            designation: String(e.designation != null ? e.designation : (e.nom != null ? e.nom : "")),
            lieu: String(e.lieu != null ? e.lieu : "")
        };
    }

    function extraireListe(brut) {
        if (Array.isArray(brut)) return brut;
        if (brut && Array.isArray(brut.content)) return brut.content;
        return [];
    }

    function afficherMessage(texte) {
        const flash = $("flash");
        flash.textContent = texte;
        flash.hidden = false;
        clearTimeout(minuterieMessage);
        minuterieMessage = setTimeout(() => { flash.hidden = true; }, 4000);
    }

    // ---- Liste ----
    function etat(titre, texte, action) {
        const zone = $("stateBox");
        zone.textContent = "";

        if (!titre) return;

        const bloc = el("div", "state");
        bloc.append(el("strong", "", titre), document.createTextNode(texte));

        if (action) {
            bloc.appendChild(document.createElement("br"));
            const bouton = el("button", "btn btn-primary btn-sm", action.libelle);
            bouton.type = "button";
            bouton.style.marginTop = "12px";
            bouton.addEventListener("click", action.fonction);
            bloc.appendChild(bouton);
        }

        zone.appendChild(bloc);
    }

    function afficherListe() {
        const requete = simplifier($("searchInput").value.trim());
        const corps = $("tableBody");
        corps.textContent = "";

        const filtres = equipements.filter((e) =>
            !requete || simplifier(e.designation + " " + e.lieu).includes(requete));

        $("countInfo").textContent = equipements.length === 0 ? "" :
            filtres.length + (filtres.length > 1 ? " équipements" : " équipement");

        if (equipements.length === 0) {
            etat("Aucun équipement pour le moment",
                "Ajoutez le premier équipement pour pouvoir recevoir des demandes.",
                { libelle: "Ajouter un équipement", fonction: () => ouvrirFormulaire(null) });
            return;
        }

        if (filtres.length === 0) {
            etat("Aucun résultat", "Aucun équipement ne correspond à « " + $("searchInput").value.trim() + " ».");
            return;
        }

        etat("");

        filtres.forEach((e) => {
            const tr = el("tr");
            const actions = el("td");
            const groupe = el("div", "row-actions");

            const modifier = el("button", "btn btn-ghost btn-sm", "Modifier");
            modifier.type = "button";
            modifier.setAttribute("aria-label", "Modifier " + e.designation);
            modifier.addEventListener("click", () => ouvrirFormulaire(e));

            const supprimer = el("button", "btn btn-danger-ghost btn-sm", "Supprimer");
            supprimer.type = "button";
            supprimer.setAttribute("aria-label", "Supprimer " + e.designation);
            supprimer.addEventListener("click", () => ouvrirSuppression(e));

            groupe.append(modifier, supprimer);
            actions.appendChild(groupe);

            tr.append(el("td", "", e.designation), el("td", "", e.lieu), actions);
            corps.appendChild(tr);
        });
    }

    async function charger() {
        $("banner").hidden = true;
        $("countInfo").textContent = "";
        $("tableBody").textContent = "";
        etat("Chargement…", "");

        try {
            const brut = await api.get(ENDPOINTS.equipements);
            equipements = extraireListe(brut).map(normaliser);
            afficherListe();
        } catch (err) {
            equipements = [];
            etat("Données indisponibles", "La liste n'a pas pu être chargée. Rechargez la page quand le serveur répond.");
            $("banner").textContent = err.message;
            $("banner").hidden = false;
        }
    }

    // ---- Formulaire d'ajout / modification ----
    const dialogueForm = $("formDialog");

    function effacerErreurs() {
        ["designation", "lieu"].forEach((id) => {
            $(id).setAttribute("aria-invalid", "false");
            $(id + "Error").hidden = true;
        });
        $("formError").hidden = true;
    }

    function ouvrirFormulaire(equipement) {
        enEdition = equipement;
        effacerErreurs();

        $("formTitle").textContent = equipement ? "Modifier l'équipement" : "Ajouter un équipement";
        $("designation").value = equipement ? equipement.designation : "";
        $("lieu").value = equipement ? equipement.lieu : "";

        dialogueForm.showModal();
        $("designation").focus();
    }

    function signaler(id, message) {
        $(id).setAttribute("aria-invalid", "true");
        $(id + "Error").textContent = message;
        $(id + "Error").hidden = false;
    }

    function valider() {
        effacerErreurs();
        let valide = true;

        if (!$("designation").value.trim()) {
            signaler("designation", "Saisissez la désignation de l'équipement.");
            valide = false;
        }

        if (!$("lieu").value.trim()) {
            signaler("lieu", "Saisissez le lieu où se trouve l'équipement.");
            valide = false;
        }

        if (!valide) {
            const premier = document.querySelector("#equipForm [aria-invalid='true']");
            if (premier) premier.focus();
        }

        return valide;
    }

    $("equipForm").addEventListener("submit", async (e) => {
        e.preventDefault();

        if (!valider()) return;

        const corps = {
            designation: $("designation").value.trim(),
            lieu: $("lieu").value.trim()
        };

        const modification = enEdition !== null;
        const bouton = $("saveBtn");
        bouton.disabled = true;

        try {
            if (modification) {
                await api.put(ENDPOINTS.equipements + "/" + enEdition.id, corps);
            } else {
                await api.post(ENDPOINTS.equipements, corps);
            }

            dialogueForm.close();
            await charger();
            afficherMessage(modification ? "Équipement modifié." : "Équipement ajouté.");
        } catch (err) {
            $("formError").textContent = err.message;
            $("formError").hidden = false;
        } finally {
            bouton.disabled = false;
        }
    });

    ["designation", "lieu"].forEach((id) => {
        $(id).addEventListener("input", () => {
            $(id).setAttribute("aria-invalid", "false");
            $(id + "Error").hidden = true;
            $("formError").hidden = true;
        });
    });

    // ---- Suppression ----
    const dialogueSuppression = $("deleteDialog");

    function ouvrirSuppression(equipement) {
        aSupprimer = equipement;
        $("deleteText").textContent =
            "« " + equipement.designation + " » (" + equipement.lieu + ") sera supprimé définitivement.";
        $("deleteError").hidden = true;
        dialogueSuppression.showModal();
    }

    $("confirmDeleteBtn").addEventListener("click", async () => {
        const bouton = $("confirmDeleteBtn");
        bouton.disabled = true;

        try {
            await api.delete(ENDPOINTS.equipements + "/" + aSupprimer.id);
            dialogueSuppression.close();
            await charger();
            afficherMessage("Équipement supprimé.");
        } catch (err) {
            $("deleteError").textContent = err.message;
            $("deleteError").hidden = false;
        } finally {
            bouton.disabled = false;
        }
    });

    // ---- Fermeture des dialogues et recherche ----
    document.querySelectorAll("[data-close]").forEach((b) => {
        b.addEventListener("click", () => b.closest("dialog").close());
    });

    $("addBtn").addEventListener("click", () => ouvrirFormulaire(null));
    $("searchInput").addEventListener("input", afficherListe);

    charger();

})();
