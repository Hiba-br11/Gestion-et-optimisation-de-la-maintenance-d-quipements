"use strict";

(function () {

    const $ = (id) => document.getElementById(id);

    // =====================================================
    // 1. CONFIGURATION DES STATUTS
    // =====================================================

    const STATUTS = [
        { cle: "OUVERTE", libelle: "Ouverte", couleur: "#1480C0" },
        { cle: "ASSIGNEE", libelle: "Assignée", couleur: "#F59E0B" },
        { cle: "EN_COURS", libelle: "En cours", couleur: "#118C93" },
        { cle: "TERMINEE", libelle: "Terminée", couleur: "#22A10A" },
        { cle: "ANNULEE", libelle: "Annulée", couleur: "#9AA5B1" }
    ];

    const CATEGORIES = [
        { cle: "RESEAU", libelle: "Réseau", couleur: "#0B4F9E" },
        { cle: "MATERIEL", libelle: "Matériel", couleur: "#118C93" },
        { cle: "LOGICIEL", libelle: "Logiciel", couleur: "#6D4AE0" }
    ];

    const PRIORITES = [
        { cle: "CRITIQUE", libelle: "Critique", couleur: "#DC2626" },
        { cle: "HAUTE", libelle: "Haute", couleur: "#F59E0B" },
        { cle: "NORMALE", libelle: "Normale", couleur: "#1480C0" },
        { cle: "BASSE", libelle: "Basse", couleur: "#9AA5B1" }
    ];

    // =====================================================
    // 2. FONCTIONS UTILITAIRES
    // =====================================================

    function cle(valeur) {
        return String(valeur)
            .normalize("NFD")
            .replace(/[\u0300-\u036f]/g, "")
            .toUpperCase()
            .replace(/[\s-]+/g, "_");
    }

    function nombre(valeur) {
        const n = Number(valeur);
        return Number.isFinite(n) ? n : 0;
    }

    function compter(objet) {
        const resultat = {};

        Object.keys(objet || {}).forEach((k) => {
            resultat[cle(k)] = nombre(objet[k]);
        });

        return resultat;
    }

    function el(tag, classe, texte) {
        const e = document.createElement(tag);

        if (classe) e.className = classe;
        if (texte !== undefined) e.textContent = texte;

        return e;
    }

    function vider(conteneur) {
        conteneur.textContent = "";
    }

    function etatVide(conteneur, titre, texte) {
        vider(conteneur);

        const bloc = el("div", "state");

        bloc.append(
            el("strong", "", titre),
            document.createTextNode(texte)
        );

        conteneur.appendChild(bloc);
    }

    // =====================================================
    // 3. NORMALISATION DES DONNÉES BACKEND
    // =====================================================

    function normaliser(brut) {
        return {
            total: nombre(brut.totalDemandes),
            pending: nombre(brut.demandesOuvertes),
            finished: nombre(brut.demandesTerminees),

            byStatus: compter(brut.demandesParStatut),
            byCategory: compter(brut.demandesParCategorie),
            byPriority: compter(brut.demandesParPriorite),

            averageResolutionDays: brut.delaiMoyenResolution ?? null,
            onTimeRate: brut.tauxRespectDelais ?? null,

            hoursByTechnician: brut.chargeParTechnicien || {},
            topFailingEquipments: brut.pannesParEquipement || {},

            waitingRequests: brut.detailDemandesEnAttente || []
        };
    }

    // =====================================================
    // 4. GESTION DES CATÉGORIES ET PRIORITÉS
    // =====================================================

    function completerDefinitions(definitions, valeurs) {

        const resultat = [...definitions];

        const couleurs = [
            "#0B4F9E",
            "#118C93",
            "#6D4AE0",
            "#F59E0B",
            "#DC2626",
            "#1480C0"
        ];

        Object.keys(valeurs).forEach((k) => {

            const existe = resultat.some((d) => d.cle === k);

            if (!existe) {

                resultat.push({
                    cle: k,

                    libelle: k
                        .toLowerCase()
                        .replace(/_/g, " ")
                        .replace(/^./, (c) => c.toUpperCase()),

                    couleur: couleurs[
                        resultat.length % couleurs.length
                    ]
                });

            }

        });

        return resultat;
    }

    // =====================================================
    // 5. GRAPHIQUE EN ANNEAU
    // =====================================================

    function afficherAnneau(
        conteneur,
        definitions,
        valeurs,
        total,
        libelleTotal
    ) {

        vider(conteneur);

        if (total === 0) {

            etatVide(
                conteneur,
                "Aucune demande pour le moment",
                "Les demandes apparaîtront ici dès qu'elles seront créées."
            );

            return;
        }

        const NS = "http://www.w3.org/2000/svg";

        const svg = document.createElementNS(NS, "svg");

        svg.setAttribute("viewBox", "0 0 42 42");
        svg.setAttribute("aria-hidden", "true");

        const fond = document.createElementNS(NS, "circle");

        fond.setAttribute("cx", "21");
        fond.setAttribute("cy", "21");
        fond.setAttribute("r", "15.9155");
        fond.setAttribute("fill", "none");
        fond.setAttribute("stroke", "var(--soft)");
        fond.setAttribute("stroke-width", "6");

        svg.appendChild(fond);

        let decalage = 0;

        definitions.forEach((d) => {

            const v = valeurs[d.cle] || 0;

            if (v <= 0) return;

            const part = (v / total) * 100;

            const c = document.createElementNS(NS, "circle");

            c.setAttribute("cx", "21");
            c.setAttribute("cy", "21");
            c.setAttribute("r", "15.9155");
            c.setAttribute("fill", "none");
            c.setAttribute("stroke", d.couleur);
            c.setAttribute("stroke-width", "6");

            c.setAttribute(
                "stroke-dasharray",
                part + " " + (100 - part)
            );

            c.setAttribute(
                "stroke-dashoffset",
                String(-decalage)
            );

            svg.appendChild(c);

            decalage += part;

        });

        const donut = el("div", "donut");

        const centre = el("div", "donut-center");

        centre.append(
            el("strong", "", String(total)),
            el("span", "", libelleTotal)
        );

        donut.append(svg, centre);

        const legende = el("ul", "legend");

        definitions.forEach((d) => {

            const li = el("li");

            const point = el("span", "dot");

            point.style.background = d.couleur;

            li.append(
                point,
                el("span", "", d.libelle),
                el("span", "count", String(valeurs[d.cle] || 0))
            );

            legende.appendChild(li);

        });

        const enveloppe = el("div", "donut-wrap");

        enveloppe.append(donut, legende);

        conteneur.appendChild(enveloppe);
    }

    // =====================================================
    // 6. GRAPHIQUES EN BARRES
    // =====================================================

    function afficherBarres(conteneur, lignes, messageVide) {

        vider(conteneur);

        const maximum = Math.max(
            0,
            ...lignes.map((l) => l.valeur)
        );

        if (lignes.length === 0 || maximum === 0) {

            etatVide(
                conteneur,
                "Pas encore de données",
                messageVide
            );

            return;
        }

        const liste = el("ul", "bars");

        lignes.forEach((l) => {

            const li = el("li");

            const haut = el("div", "bar-row-top");

            haut.append(
                el("span", "", l.libelle),
                el("span", "", l.texteValeur)
            );

            const piste = el("div", "bar-track");

            const remplissage = el("div", "bar-fill");

            remplissage.style.width =
                (l.valeur / maximum) * 100 + "%";

            if (l.couleur) {
                remplissage.style.background = l.couleur;
            }

            piste.appendChild(remplissage);

            li.append(haut, piste);

            liste.appendChild(li);

        });

        conteneur.appendChild(liste);
    }

    // =====================================================
    // 7. AFFICHAGE DU TABLEAU DE BORD
    // =====================================================

    function afficher(s) {

        // Indicateurs principaux

        $("kpiTotal").textContent = s.total;

        $("kpiAttente").textContent = s.pending;

        $("kpiEnCours").textContent =
            s.byStatus.EN_COURS || 0;

        $("kpiDelai").textContent =
        s.averageResolutionDays != null
            ? Number(s.averageResolutionDays).toFixed(1) + " j"
            : "–";

        // Répartition par statut

        const statuts = completerDefinitions(
            STATUTS,
            s.byStatus
        );

        afficherAnneau(
            $("statutBox"),
            statuts,
            s.byStatus,
            s.total,
            "au total"
        );

        // Respect des délais

        if (s.onTimeRate != null) {

            $("delaisBox").textContent =
                "Respect du planning : " +
                Number(s.onTimeRate).toFixed(1) + "%";

        } else {

            etatVide(
                $("delaisBox"),
                "Pas encore de mesure",
                "Aucune demande terminée avec les dates nécessaires."
            );
        }

        // Répartition par catégorie

        const categories = completerDefinitions(
            CATEGORIES,
            s.byCategory
        );

        afficherBarres(
            $("categorieBox"),

            categories.map((d) => ({
                libelle: d.libelle,
                couleur: d.couleur,
                valeur: s.byCategory[d.cle] || 0,
                texteValeur: String(s.byCategory[d.cle] || 0)
            })),

            "Aucune demande classée par catégorie."
        );

        // Répartition par priorité

        const priorites = completerDefinitions(
            PRIORITES,
            s.byPriority
        );

        afficherBarres(
            $("prioriteBox"),

            priorites.map((d) => ({
                libelle: d.libelle,
                couleur: d.couleur,
                valeur: s.byPriority[d.cle] || 0,
                texteValeur: String(s.byPriority[d.cle] || 0)
            })),

            "Aucune demande classée par priorité."
        );

        // Charge des techniciens

        afficherBarres(
            $("chargeBox"),

            Object.entries(s.hoursByTechnician)
                .map(([nom, heures]) => ({
                    libelle: nom,
                    valeur: nombre(heures),
                    texteValeur: heures + " h",
                    couleur: "#118C93"
                })),

            "Aucune charge de travail disponible."
        );

        // Équipements en panne

        afficherBarres(
            $("pannesBox"),

            Object.entries(s.topFailingEquipments)
                .sort((a, b) => b[1] - a[1])
                .map(([nom, total]) => ({
                    libelle: nom,
                    valeur: nombre(total),
                    texteValeur: String(total),
                    couleur: "#0B4F9E"
                })),

            "Aucune panne enregistrée."
        );

        // Demandes en attente

        const attente = $("attenteBox");
        vider(attente);
        if (s.waitingRequests.length === 0) {
            etatVide(
                attente,
                "Aucune demande en attente",
                "Aucune demande ouverte pour le moment."
            );

        } else {
            const liste = el("ul", "bars");
            s.waitingRequests.forEach((d) => {
                const li = el("li");
                li.append(
                    el("strong", "", d.code),
                    el("div", "", "Équipement : " + d.equipement),
                    el("div", "", "Priorité : " + d.priorite),
                    el("div", "", "Date : " + d.dateSignalement)
                );
                liste.appendChild(li);
            });
            attente.appendChild(liste);
        }

    }

    // =====================================================
    // 8. GESTION DES ERREURS
    // =====================================================

    function afficherIndisponible() {

        $("kpiTotal").textContent = "–";
        $("kpiAttente").textContent = "–";
        $("kpiEnCours").textContent = "–";
        $("kpiDelai").textContent = "–";

        [
            "statutBox",
            "delaisBox",
            "categorieBox",
            "prioriteBox",
            "chargeBox",
            "pannesBox",
            "attenteBox"
        ].forEach((id) => {

            etatVide(
                $(id),
                "Données indisponibles",
                "Actualisez la page quand le serveur répond."
            );

        });

    }

    // =====================================================
    // 9. CHARGEMENT DES DONNÉES DEPUIS L'API
    // =====================================================

    async function charger() {

        const bouton = $("refreshBtn");
        const banniere = $("banner");

        bouton.disabled = true;
        banniere.hidden = true;

        $("updateInfo").textContent =
            "Chargement des données…";

        try {

            const brut = await api.get(
                ENDPOINTS.statistiques
            );

            console.log("Statistiques backend :", brut);

            afficher(normaliser(brut));

            $("updateInfo").textContent =
                "Dernière mise à jour à " +
                new Date().toLocaleTimeString("fr-FR", {
                    hour: "2-digit",
                    minute: "2-digit"
                });

        } catch (err) {

            console.error("Erreur statistiques :", err);

            afficherIndisponible();

            banniere.textContent =
                err.message || "Erreur de connexion au serveur.";

            banniere.hidden = false;

            $("updateInfo").textContent =
                "Les données n'ont pas pu être chargées.";

        } finally {

            bouton.disabled = false;

        }

    }

    // =====================================================
    // 10. INITIALISATION
    // =====================================================

    $("refreshBtn").addEventListener("click", charger);

    charger();

})();