"use strict";

(function () {

    /* ============================================================
     * FORMAT DE DONNÉES (lu dans TechnicienController et les entités)
     *   GET    /api/techniciens
     *          -> [ { id, prenom, competences: ["RESEAU","MATERIEL"],
     *                 indisponibilites: [ { id, date: "2026-11-23", motif } ] } ]
     *   POST   /api/techniciens        <- { prenom, competences: [...] }   (201)
     *   PUT    /api/techniciens/{id}   <- { prenom, competences: [...] }
     *   DELETE /api/techniciens/{id}                                       (204)
     *   POST   /api/techniciens/{id}/indisponibilites   <- { date, motif } (201)
     *   DELETE /api/techniciens/{id}/indisponibilites/{indispoId}          (204)
     * Compétences possibles : RESEAU, MATERIEL, LOGICIEL.
     * Une même date ne peut être déclarée qu'une fois par technicien.
     * ============================================================ */

    const $ = (id) => document.getElementById(id);

    const COMPETENCES = {
        RESEAU:   { libelle: "Réseau",   couleur: "#0B4F9E" },
        MATERIEL: { libelle: "Matériel", couleur: "#118C93" },
        LOGICIEL: { libelle: "Logiciel", couleur: "#6D4AE0" }
    };

    let techniciens = [];
    let enEdition = null;
    let aSupprimer = null;
    let idIndispo = null;     // technicien dont on gère les indisponibilités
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

    function cleCompetence(valeur) {
        return simplifier(valeur).toUpperCase();
    }

    // "2026-11-23" -> Date locale (évite le décalage de fuseau horaire)
    function lireDate(texte) {
        const [a, m, j] = String(texte).split("-").map(Number);
        return new Date(a, m - 1, j);
    }

    function formaterDate(texte) {
        return lireDate(texte).toLocaleDateString("fr-FR",
            { weekday: "long", day: "numeric", month: "long", year: "numeric" });
    }

    function normaliser(t) {
        const competences = (Array.isArray(t.competences) ? t.competences : [])
            .map(cleCompetence).filter((c) => COMPETENCES[c]);

        const indisponibilites = (Array.isArray(t.indisponibilites) ? t.indisponibilites : [])
            .map((i) => ({ id: i.id, date: String(i.date), motif: i.motif || "" }))
            .sort((a, b) => a.date.localeCompare(b.date));

        return { id: t.id, prenom: String(t.prenom || ""), competences, indisponibilites };
    }

    function afficherMessage(texte) {
        const flash = $("flash");
        flash.textContent = texte;
        flash.hidden = false;
        clearTimeout(minuterieMessage);
        minuterieMessage = setTimeout(() => { flash.hidden = true; }, 4000);
    }

    function pastilles(competences) {
        const groupe = el("div", "chips");
        competences.forEach((c) => {
            const badge = el("span", "badge", COMPETENCES[c].libelle);
            badge.style.background = COMPETENCES[c].couleur;
            groupe.appendChild(badge);
        });
        return groupe;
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

    function resumeIndispos(t) {
        if (t.indisponibilites.length === 0) return "Aucune";

        const aujourdhui = new Date();
        aujourdhui.setHours(0, 0, 0, 0);

        const nombre = t.indisponibilites.length + (t.indisponibilites.length > 1 ? " jours" : " jour");
        const prochaine = t.indisponibilites.find((i) => lireDate(i.date) >= aujourdhui);

        return prochaine
            ? nombre + " (prochaine : " + lireDate(prochaine.date).toLocaleDateString("fr-FR",
                { day: "numeric", month: "short", year: "numeric" }) + ")"
            : nombre + " (toutes passées)";
    }

    function afficherListe() {
        const requete = simplifier($("searchInput").value.trim());
        const filtre = $("competenceFilter").value;
        const corps = $("tableBody");
        corps.textContent = "";

        const filtres = techniciens.filter((t) =>
            (!requete || simplifier(t.prenom).includes(requete)) &&
            (!filtre || t.competences.includes(filtre)));

        $("countInfo").textContent = techniciens.length === 0 ? "" :
            filtres.length + (filtres.length > 1 ? " techniciens" : " technicien");

        if (techniciens.length === 0) {
            etat("Aucun technicien pour le moment",
                "Ajoutez les techniciens pour pouvoir leur affecter des interventions.",
                { libelle: "Ajouter un technicien", fonction: () => ouvrirFormulaire(null) });
            return;
        }

        if (filtres.length === 0) {
            etat("Aucun résultat", "Aucun technicien ne correspond à cette recherche.");
            return;
        }

        etat("");

        filtres.forEach((t) => {
            const tr = el("tr");

            const tdCompetences = el("td");
            tdCompetences.appendChild(pastilles(t.competences));

            const actions = el("td");
            const groupe = el("div", "row-actions");

            const indispos = el("button", "btn btn-ghost btn-sm", "Indisponibilités");
            indispos.type = "button";
            indispos.setAttribute("aria-label", "Gérer les indisponibilités de " + t.prenom);
            indispos.addEventListener("click", () => ouvrirIndispos(t.id));

            const modifier = el("button", "btn btn-ghost btn-sm", "Modifier");
            modifier.type = "button";
            modifier.setAttribute("aria-label", "Modifier " + t.prenom);
            modifier.addEventListener("click", () => ouvrirFormulaire(t));

            const supprimer = el("button", "btn btn-danger-ghost btn-sm", "Supprimer");
            supprimer.type = "button";
            supprimer.setAttribute("aria-label", "Supprimer " + t.prenom);
            supprimer.addEventListener("click", () => ouvrirSuppression(t));

            groupe.append(indispos, modifier, supprimer);
            actions.appendChild(groupe);

            tr.append(el("td", "", t.prenom), tdCompetences, el("td", "", resumeIndispos(t)), actions);
            corps.appendChild(tr);
        });
    }

    async function recharger() {
        const brut = await api.get(ENDPOINTS.techniciens);
        const liste = Array.isArray(brut) ? brut : (brut && Array.isArray(brut.content) ? brut.content : []);
        techniciens = liste.map(normaliser);
        afficherListe();
    }

    async function charger() {
        $("banner").hidden = true;
        $("countInfo").textContent = "";
        $("tableBody").textContent = "";
        etat("Chargement…", "");

        try {
            await recharger();
        } catch (err) {
            techniciens = [];
            etat("Données indisponibles", "La liste n'a pas pu être chargée. Rechargez la page quand le serveur répond.");
            $("banner").textContent = err.message;
            $("banner").hidden = false;
        }
    }

    // ---- Formulaire d'ajout / modification ----
    const dialogueForm = $("formDialog");

    function cases() {
        return Array.from(document.querySelectorAll("#techForm input[name='competence']"));
    }

    function effacerErreurs() {
        $("prenom").setAttribute("aria-invalid", "false");
        $("prenomError").hidden = true;
        $("competencesError").hidden = true;
        $("formError").hidden = true;
    }

    function ouvrirFormulaire(technicien) {
        enEdition = technicien;
        effacerErreurs();

        $("formTitle").textContent = technicien ? "Modifier le technicien" : "Ajouter un technicien";
        $("prenom").value = technicien ? technicien.prenom : "";
        cases().forEach((c) => { c.checked = technicien ? technicien.competences.includes(c.value) : false; });

        dialogueForm.showModal();
        $("prenom").focus();
    }

    function valider() {
        effacerErreurs();
        let valide = true;

        if (!$("prenom").value.trim()) {
            $("prenom").setAttribute("aria-invalid", "true");
            $("prenomError").textContent = "Saisissez le prénom du technicien.";
            $("prenomError").hidden = false;
            valide = false;
        }

        if (!cases().some((c) => c.checked)) {
            $("competencesError").textContent = "Choisissez au moins une compétence.";
            $("competencesError").hidden = false;
            valide = false;
        }

        if (!valide) {
            $("prenom").getAttribute("aria-invalid") === "true" ? $("prenom").focus() : cases()[0].focus();
        }

        return valide;
    }

    $("techForm").addEventListener("submit", async (e) => {
        e.preventDefault();

        if (!valider()) return;

        const corps = {
            prenom: $("prenom").value.trim(),
            competences: cases().filter((c) => c.checked).map((c) => c.value)
        };

        const modification = enEdition !== null;
        const bouton = $("saveBtn");
        bouton.disabled = true;

        try {
            if (modification) {
                await api.put(ENDPOINTS.techniciens + "/" + enEdition.id, corps);
            } else {
                await api.post(ENDPOINTS.techniciens, corps);
            }

            dialogueForm.close();
            await recharger();
            afficherMessage(modification ? "Technicien modifié." : "Technicien ajouté.");
        } catch (err) {
            $("formError").textContent = err.message;
            $("formError").hidden = false;
        } finally {
            bouton.disabled = false;
        }
    });

    $("prenom").addEventListener("input", () => {
        $("prenom").setAttribute("aria-invalid", "false");
        $("prenomError").hidden = true;
        $("formError").hidden = true;
    });

    cases().forEach((c) => c.addEventListener("change", () => {
        $("competencesError").hidden = true;
        $("formError").hidden = true;
    }));

    // ---- Indisponibilités ----
    const dialogueIndispo = $("indispoDialog");

    function rendreIndispos() {
        const t = techniciens.find((x) => x.id === idIndispo);
        if (!t) return;

        $("indispoTitle").textContent = "Indisponibilités de " + t.prenom;
        $("indispoSub").textContent =
            "Un technicien indisponible ne reçoit aucune intervention ce jour-là.";

        const liste = $("indispoList");
        liste.textContent = "";
        $("indispoEmpty").hidden = t.indisponibilites.length > 0;

        t.indisponibilites.forEach((i) => {
            const li = el("li");
            const texte = el("div");
            texte.appendChild(el("span", "indispo-date", formaterDate(i.date)));
            if (i.motif) texte.appendChild(el("span", "indispo-motif", i.motif));

            const retirer = el("button", "btn btn-danger-ghost btn-sm", "Retirer");
            retirer.type = "button";
            retirer.setAttribute("aria-label", "Retirer l'indisponibilité du " + formaterDate(i.date));
            retirer.addEventListener("click", () => retirerIndispo(i));

            li.append(texte, retirer);
            liste.appendChild(li);
        });
    }

    function ouvrirIndispos(id) {
        idIndispo = id;
        $("indispoError").hidden = true;
        $("indispoDate").value = "";
        $("indispoMotif").value = "";
        $("indispoDate").setAttribute("aria-invalid", "false");
        rendreIndispos();
        dialogueIndispo.showModal();
        $("indispoDate").focus();
    }

    $("indispoForm").addEventListener("submit", async (e) => {
        e.preventDefault();
        $("indispoError").hidden = true;

        if (!$("indispoDate").value) {
            $("indispoDate").setAttribute("aria-invalid", "true");
            $("indispoError").textContent = "Choisissez la date d'indisponibilité.";
            $("indispoError").hidden = false;
            $("indispoDate").focus();
            return;
        }

        const bouton = $("indispoAddBtn");
        bouton.disabled = true;

        try {
            await api.post(ENDPOINTS.techniciens + "/" + idIndispo + "/indisponibilites", {
                date: $("indispoDate").value,
                motif: $("indispoMotif").value.trim() || null
            });

            await recharger();
            rendreIndispos();
            $("indispoDate").value = "";
            $("indispoMotif").value = "";
            afficherMessage("Indisponibilité ajoutée.");
        } catch (err) {
            $("indispoError").textContent = err.statut === 409
                ? "Ce technicien est déjà indisponible ce jour-là."
                : err.message;
            $("indispoError").hidden = false;
        } finally {
            bouton.disabled = false;
        }
    });

    $("indispoDate").addEventListener("input", () => {
        $("indispoDate").setAttribute("aria-invalid", "false");
        $("indispoError").hidden = true;
    });

    async function retirerIndispo(indispo) {
        $("indispoError").hidden = true;

        try {
            await api.delete(ENDPOINTS.techniciens + "/" + idIndispo + "/indisponibilites/" + indispo.id);
            await recharger();
            rendreIndispos();
            afficherMessage("Indisponibilité retirée.");
        } catch (err) {
            $("indispoError").textContent = err.message;
            $("indispoError").hidden = false;
        }
    }

    // ---- Suppression ----
    const dialogueSuppression = $("deleteDialog");

    function ouvrirSuppression(technicien) {
        aSupprimer = technicien;
        $("deleteText").textContent =
            technicien.prenom + " sera supprimé définitivement, avec ses jours d'indisponibilité.";
        $("deleteError").hidden = true;
        dialogueSuppression.showModal();
    }

    $("confirmDeleteBtn").addEventListener("click", async () => {
        const bouton = $("confirmDeleteBtn");
        bouton.disabled = true;

        try {
            await api.delete(ENDPOINTS.techniciens + "/" + aSupprimer.id);
            dialogueSuppression.close();
            await recharger();
            afficherMessage("Technicien supprimé.");
        } catch (err) {
            $("deleteError").textContent = err.message;
            $("deleteError").hidden = false;
        } finally {
            bouton.disabled = false;
        }
    });

    // ---- Fermeture des dialogues, recherche, filtre ----
    document.querySelectorAll("[data-close]").forEach((b) => {
        b.addEventListener("click", () => b.closest("dialog").close());
    });

    $("addBtn").addEventListener("click", () => ouvrirFormulaire(null));
    $("searchInput").addEventListener("input", afficherListe);
    $("competenceFilter").addEventListener("change", afficherListe);

    charger();

})();
