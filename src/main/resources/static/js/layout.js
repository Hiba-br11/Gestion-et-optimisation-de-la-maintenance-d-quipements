"use strict";

/*
 * Construit le menu latéral et l'en-tête des pages internes.
 * Chaque page déclare dans <body> : data-role, data-page et data-title.
 * Attention : la vérification du rôle faite ici sert au confort d'affichage.
 * La vraie protection reste côté backend.
 */
(function () {

    const PAGE_PAR_ROLE = {
        RESPONSABLE: "/responsable/tableau-de-bord.html",
        TECHNICIEN: "/technicien/interventions.html",
        DEMANDEUR: "/demandeur/mes-demandes.html"
    };

    const MENUS = {
        RESPONSABLE: [
            { id: "tableau-de-bord", icone: "▦", texte: "Tableau de bord", href: "/responsable/tableau-de-bord.html" },
            { id: "equipements",     icone: "⚙", texte: "Équipements",     href: "/responsable/equipements.html" },
            { id: "techniciens",     icone: "♟", texte: "Techniciens",     href: "/responsable/techniciens.html" },
            { id: "demandes",        icone: "✉", texte: "Demandes",        href: "/responsable/demandes.html" },
            { id: "planning",        icone: "▥", texte: "Planning",        href: "/responsable/planning.html" },
            { id: "utilisateurs",    icone: "♙", texte: "Utilisateurs",    href: "/responsable/utilisateurs.html" }
        ],

        TECHNICIEN: [
            { id: "tableau-de-bord", icone: "▦", texte: "Tableau de bord", href: "/technicien/tableau-de-bord.html" },
            { id: "interventions", icone: "⚙", texte: "Mes interventions", href: "/technicien/interventions.html" },
            { id: "planning", icone: "▥", texte: "Mon planning", href: "/technicien/planning.html" },
            { id: "comptes-rendus", icone: "▤", texte: "Comptes rendus", href: "/technicien/comptes-rendus.html" },
            { id: "indisponibilites", icone: "▣", texte: "Mes indisponibilités", href: "/technicien/indisponibilites.html" },
            { id: "profil", icone: "♙", texte: "Mon profil", href: "/technicien/profil.html" }
        ],

        DEMANDEUR: [
            { id: "mes-demandes",    icone: "✉", texte: "Mes demandes",     href: "/demandeur/mes-demandes.html" },
            { id: "nouvelle-demande", icone: "＋", texte: "Nouvelle demande", href: "/demandeur/nouvelle-demande.html" }
        ]
    };

    const LIBELLE_ROLE = {
        RESPONSABLE: "Responsable",
        TECHNICIEN: "Technicien",
        DEMANDEUR: "Demandeur"
    };

    function lireSession() {
        try {
            return JSON.parse(sessionStorage.getItem(CLE_SESSION));
        } catch (e) {
            return null;
        }
    }

    const session = lireSession();
    const roleAttendu = document.body.dataset.role;

    // Pas connecté : retour à la page de connexion
    if (!session || !session.role) {
        window.location.replace("/connexion");
        return;
    }

    // Mauvais rôle pour cette page : redirection vers sa propre page
    if (session.role !== roleAttendu) {
        window.location.replace(PAGE_PAR_ROLE[session.role] || "/connexion");
        return;
    }

    const root = document.documentElement;
    const body = document.body;

    // ---- Thème (même réglage que le reste du site) ----
    root.dataset.theme =
        localStorage.getItem("theme") ||
        (window.matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light");

    function el(tag, classe, texte) {
        const e = document.createElement(tag);
        if (classe) e.className = classe;
        if (texte !== undefined) e.textContent = texte;
        return e;
    }

    // ---- Menu latéral ----
    const sidebar = document.getElementById("sidebar");

    const marque = el("a", "side-brand");
    marque.href = "/";
    marque.append(el("span", "side-brand-mark", "⚙"), el("span", "", "Maint-IT"));

    const nav = el("nav", "side-nav");
    nav.setAttribute("aria-label", "Navigation principale");

    (MENUS[session.role] || []).forEach((item) => {
        const lien = el("a");
        lien.href = item.href;
        lien.append(el("span", "side-icon", item.icone), el("span", "", item.texte));
        if (item.id === body.dataset.page) lien.setAttribute("aria-current", "page");
        nav.appendChild(lien);
    });

    const pied = el("div", "side-foot");
    const deconnexion = el("button", "side-logout");
    deconnexion.type = "button";
    deconnexion.append(el("span", "side-icon", "⏻"), el("span", "", "Déconnexion"));
    pied.appendChild(deconnexion);

    sidebar.append(marque, nav, pied);

    // ---- En-tête ----
    const topbar = document.getElementById("topbar");

    const menuBtn = el("button", "icon-btn menu-btn", "☰");
    menuBtn.type = "button";
    menuBtn.setAttribute("aria-label", "Ouvrir le menu");

    const titre = el("h1", "", body.dataset.title || "");

    const themeBtn = el("button", "icon-btn", "☼ ☾");
    themeBtn.type = "button";
    themeBtn.setAttribute("aria-label", "Changer le thème");

    const nomAffiche =
        session.nomComplet ||
        [session.prenom, session.nom].filter(Boolean).join(" ") ||
        session.email || "Utilisateur";

    const initiales = nomAffiche
        .split(/[\s@.]+/).filter(Boolean).slice(0, 2)
        .map((m) => m[0].toUpperCase()).join("");

    const chip = el("div", "user-chip");
    const texteChip = el("div");
    texteChip.append(el("strong", "", nomAffiche), el("small", "", LIBELLE_ROLE[session.role]));
    chip.append(el("span", "user-avatar", initiales), texteChip);

    topbar.append(menuBtn, titre, themeBtn, chip);

    // ---- Actions ----
    themeBtn.addEventListener("click", () => {
        const suivant = root.dataset.theme === "dark" ? "light" : "dark";
        root.dataset.theme = suivant;
        localStorage.setItem("theme", suivant);
    });

    menuBtn.addEventListener("click", () => body.classList.toggle("sidebar-open"));

    document.addEventListener("click", (e) => {
        if (body.classList.contains("sidebar-open") &&
            !sidebar.contains(e.target) && e.target !== menuBtn) {
            body.classList.remove("sidebar-open");
        }
    });

    deconnexion.addEventListener("click", async () => {
        deconnexion.disabled = true;

        try {
            await api.post(ENDPOINTS.deconnexion);
        } catch (e) {
            // Même si la route n'existe pas encore, on ferme la session côté navigateur
        }

        sessionStorage.removeItem(CLE_SESSION);
        window.location.replace("/connexion");
    });

    body.classList.add("ready");

})();
