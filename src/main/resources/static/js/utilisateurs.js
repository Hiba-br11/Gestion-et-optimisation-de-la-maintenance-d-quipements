"use strict";

(function () {

    const $ = (id) => document.getElementById(id);

    const endpoint = ENDPOINTS.utilisateurs;

    let utilisateurs = [];
    let techniciens = [];
    let utilisateurId = null;
    let suppressionId = null;

    // =====================================
    // 1. MESSAGES
    // =====================================

    function message(id, texte) {
        $(id).textContent = texte || "";
        $(id).hidden = !texte;
    }

    function creer(tag, texte, classe) {
        const element = document.createElement(tag);

        if (texte !== undefined) {
            element.textContent = texte;
        }

        if (classe) {
            element.className = classe;
        }

        return element;
    }

    // =====================================
    // 2. CHARGEMENT DES DONNEES
    // =====================================

    async function charger() {

        try {

            message("banner", "");

            const [users, techs] = await Promise.all([
                api.get(endpoint),
                api.get(ENDPOINTS.techniciens)
            ]);

            utilisateurs = Array.isArray(users)
                ? users : users.content || [];

            techniciens = Array.isArray(techs)
                ? techs : techs.content || [];

            afficher();

        } catch (err) {

            message("banner", err.message);

        }
    }

    // =====================================
    // 3. AFFICHER LES UTILISATEURS
    // =====================================

    function afficher() {

        const recherche = $("searchInput")
            .value.trim().toLowerCase();

        const role = $("roleFilter").value;

        const liste = utilisateurs.filter((u) => {

            const correspondRecherche =
                String(u.prenom || "")
                    .toLowerCase().includes(recherche)
                ||
                String(u.email || "")
                    .toLowerCase().includes(recherche);

            return correspondRecherche &&
                (!role || u.role === role);
        });

        const tbody = $("tableBody");

        tbody.textContent = "";

        $("countInfo").textContent =
            liste.length + " utilisateur(s)";

        $("stateBox").textContent =
            liste.length === 0
                ? "Aucun utilisateur trouvé."
                : "";

        liste.forEach((u) => {

            const tr = creer("tr");

            const tech = techniciens.find(
                (t) => String(t.id) === String(u.technicienId)
            );

            tr.append(
                creer("td", u.prenom),
                creer("td", u.email),
                creer("td", u.role),
                creer("td", tech ? tech.prenom : "—")
            );

            const actions = creer("td");

            const modifier = creer(
                "button", "Modifier", "btn btn-ghost"
            );

            modifier.type = "button";

            modifier.addEventListener("click", () => {
                ouvrirModification(u);
            });

            const supprimer = creer(
                "button", "Supprimer", "btn btn-danger"
            );

            supprimer.type = "button";

            supprimer.addEventListener("click", () => {

                suppressionId = u.id;

                $("deleteText").textContent =
                    "Voulez-vous supprimer le compte de "
                    + u.prenom + " ?";

                message("deleteError", "");

                $("deleteDialog").showModal();
            });

            actions.append(modifier, supprimer);

            tr.appendChild(actions);
            tbody.appendChild(tr);
        });
    }

    // =====================================
    // 4. TECHNICIENS DISPONIBLES
    // =====================================

    function actualiserTechniciens(techId = null) {

        const select = $("technicienId");

        select.textContent = "";

        const option = creer(
            "option", "Choisir un technicien"
        );

        option.value = "";

        select.appendChild(option);

        techniciens.forEach((t) => {

            const dejaUtilise = utilisateurs.some((u) =>
                String(u.technicienId) === String(t.id)
                &&
                String(u.id) !== String(utilisateurId)
            );

            if (dejaUtilise) return;

            const choix = creer("option", t.prenom);

            choix.value = t.id;

            select.appendChild(choix);
        });

        select.value = techId == null
            ? "" : String(techId);
    }

    // =====================================
    // 5. AFFICHER LE CHAMP TECHNICIEN
    // =====================================

    function actualiserRole() {

        const estTechnicien =
            $("role").value === "TECHNICIEN";

        $("technicienGroup").hidden = !estTechnicien;

        $("technicienId").required = estTechnicien;

        if (!estTechnicien) {
            $("technicienId").value = "";
        }
    }

    $("role").addEventListener("change", () => {

        actualiserTechniciens();
        actualiserRole();

    });

    // =====================================
    // 6. AJOUTER
    // =====================================

    function ouvrirAjout() {

        utilisateurId = null;

        $("userForm").reset();

        $("formTitle").textContent =
            "Ajouter un utilisateur";

        $("motDePasse").required = true;

        $("passwordHelp").textContent =
            "Au moins 6 caractères.";

        message("formError", "");

        actualiserTechniciens();
        actualiserRole();

        $("formDialog").showModal();
    }

    // =====================================
    // 7. MODIFIER
    // =====================================

    function ouvrirModification(u) {

        utilisateurId = u.id;

        $("userForm").reset();

        $("formTitle").textContent =
            "Modifier un utilisateur";

        $("prenom").value = u.prenom;
        $("email").value = u.email;
        $("role").value = u.role;

        $("motDePasse").required = false;

        $("passwordHelp").textContent =
            "Laisser vide pour conserver le mot de passe.";

        actualiserTechniciens(u.technicienId);
        actualiserRole();

        message("formError", "");

        $("formDialog").showModal();
    }

    // =====================================
    // 8. ENREGISTRER
    // =====================================

    $("userForm").addEventListener("submit", async (e) => {

        e.preventDefault();

        message("formError", "");

        const role = $("role").value;

        const donnees = {
            prenom: $("prenom").value.trim(),
            email: $("email").value.trim(),
            motDePasse: $("motDePasse").value,
            role: role,

            technicienId: role === "TECHNICIEN"
                ? Number($("technicienId").value)
                : null
        };

        if (role === "TECHNICIEN" &&
            !$("technicienId").value) {

            message("formError",
                "Sélectionnez un technicien.");

            return;
        }

        $("saveBtn").disabled = true;

        try {

            if (utilisateurId === null) {

                await api.post(endpoint, donnees);

                message("flash",
                    "Utilisateur créé avec succès.");

            } else {

                await api.put(
                    endpoint + "/" + utilisateurId,
                    donnees
                );

                message("flash",
                    "Utilisateur modifié avec succès.");
            }

            $("formDialog").close();

            await charger();

        } catch (err) {

            message("formError", err.message);

        } finally {

            $("saveBtn").disabled = false;
        }
    });

    // =====================================
    // 9. SUPPRIMER
    // =====================================

    $("confirmDeleteBtn").addEventListener(
        "click", async () => {

        if (suppressionId === null) return;

        $("confirmDeleteBtn").disabled = true;

        try {

            await api.delete(
                endpoint + "/" + suppressionId
            );

            $("deleteDialog").close();

            suppressionId = null;

            message("flash",
                "Utilisateur supprimé.");

            await charger();

        } catch (err) {

            message("deleteError", err.message);

        } finally {

            $("confirmDeleteBtn").disabled = false;
        }
    });

    // =====================================
    // 10. EVENEMENTS
    // =====================================

    document.querySelectorAll("[data-close]")
        .forEach((bouton) => {

            bouton.addEventListener("click", () => {
                bouton.closest("dialog").close();
            });

        });

    $("searchInput").addEventListener(
        "input", afficher
    );

    $("roleFilter").addEventListener(
        "change", afficher
    );

    $("addBtn").addEventListener(
        "click", ouvrirAjout
    );

    // =====================================
    // 11. INITIALISATION
    // =====================================

    charger();

})();