"use strict";

/*
 * FORMAT ENVOYÉ (confirmé avec Omar, DemandeController) :
 *   POST /api/demandes
 *   { equipementId, categorie, priorite, dureeEstimee, dateSignalement }
 * categorie  : RESEAU | MATERIEL | LOGICIEL
 * priorite   : CRITIQUE | HAUTE | NORMALE | BASSE
 * dureeEstimee : entier entre 1 et 8 (heures)
 *
 * Remarque : l'API n'accepte pas encore de champ "description". Tant que ce
 * n'est pas ajouté côté serveur, aucun champ de ce type n'est proposé ici.
 */

(function () {

    const $ = (id) => document.getElementById(id);

    function aujourdHui() {
        const d = new Date();
        return d.getFullYear() + "-" +
            String(d.getMonth() + 1).padStart(2, "0") + "-" +
            String(d.getDate()).padStart(2, "0");
    }

    $("dateSignalement").value = aujourdHui();
    $("dateSignalement").max = aujourdHui();

    function remplir(select, texte) {
        select.innerHTML = "";
        const option = document.createElement("option");
        option.value = "";
        option.textContent = texte;
        select.appendChild(option);
    }

    async function chargerEquipements() {
        const select = $("equipementId");

        try {
            const brut = await api.get(ENDPOINTS.equipements);
            const liste = Array.isArray(brut) ? brut : (brut && brut.content) || [];

            remplir(select, "Choisir un équipement…");

            if (liste.length === 0) {
                remplir(select, "Aucun équipement enregistré");
                select.disabled = true;
                return;
            }

            liste.forEach((e) => {
                const option = document.createElement("option");
                option.value = e.id;
                option.textContent = e.designation + (e.lieu ? " — " + e.lieu : "");
                select.appendChild(option);
            });
        } catch (err) {
            remplir(select, "Impossible de charger les équipements");
            select.disabled = true;
            $("formError").textContent = err.message;
            $("formError").hidden = false;
        }
    }

    function effacerErreurs() {
        ["equipement", "categorie", "priorite", "duree", "date"].forEach((p) => {
            $(p + "Error").hidden = true;
        });
        $("formError").hidden = true;
    }

    function signaler(champ, message) {
        $(champ + "Error").textContent = message;
        $(champ + "Error").hidden = false;
    }

    function valider() {
        effacerErreurs();
        let valide = true;

        if (!$("equipementId").value) {
            signaler("equipement", "Choisissez l'équipement concerné.");
            valide = false;
        }
        if (!$("categorie").value) {
            signaler("categorie", "Choisissez une catégorie.");
            valide = false;
        }
        if (!$("priorite").value) {
            signaler("priorite", "Choisissez un niveau d'urgence.");
            valide = false;
        }

        const duree = Number($("dureeEstimee").value);
        if (!$("dureeEstimee").value || !Number.isInteger(duree) || duree < 1 || duree > 8) {
            signaler("duree", "La durée doit être un nombre entier entre 1 et 8 heures.");
            valide = false;
        }

        if (!$("dateSignalement").value) {
            signaler("date", "Choisissez la date de signalement.");
            valide = false;
        }

        return valide;
    }

    $("demandeForm").addEventListener("submit", async (e) => {
        e.preventDefault();

        if (!valider()) return;

        const bouton = $("saveBtn");
        bouton.disabled = true;
        bouton.textContent = "Envoi en cours…";

        try {
            await api.post(ENDPOINTS.demandes, {
                equipementId: Number($("equipementId").value),
                categorie: $("categorie").value,
                priorite: $("priorite").value,
                dureeEstimee: Number($("dureeEstimee").value),
                dateSignalement: $("dateSignalement").value
            });

            window.location.href = "/demandeur/mes-demandes.html";
        } catch (err) {
            $("formError").textContent = err.message;
            $("formError").hidden = false;
        } finally {
            bouton.disabled = false;
            bouton.textContent = "Envoyer la demande";
        }
    });

    chargerEquipements();

})();
