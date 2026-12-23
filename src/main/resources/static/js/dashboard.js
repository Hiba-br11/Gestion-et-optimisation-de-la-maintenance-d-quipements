"use strict";

(function () {

    const $ = (id) => document.getElementById(id);

    /* ============================================================
     * FORMAT DE DONNÉES ATTENDU (à valider avec le backend)
     * GET /api/statistiques  doit renvoyer :
     * {
     *   total: 9,
     *   parStatut:    { OUVERTE: 4, ASSIGNEE: 3, EN_COURS: 1, TERMINEE: 1, ANNULEE: 0 },
     *   parCategorie: { RESEAU: 4, MATERIEL: 4, LOGICIEL: 1 },
     *   parPriorite:  { CRITIQUE: 1, HAUTE: 2, NORMALE: 5, BASSE: 1 },
     *   delaiMoyenJours: 7,
     *   tauxRespectDelais: 100,                       // en pourcentage
     *   chargeTechniciens: [ { nom: "Samir", heures: 6 } ],
     *   equipementsEnPanne: [ { designation: "Serveur de fichiers", nombre: 3 } ],
     *   demandesEnAttente: [ { id: 2, equipement: "Serveur de fichiers",
     *                          priorite: "HAUTE", dateSignalement: "2026-11-20" } ]
     * }
     * Si le backend renvoie une autre forme, on modifie seulement normaliser().
     * ============================================================ */

    const STATUTS = [
        { cle: "OUVERTE",  libelle: "Ouverte",  couleur: "#1480C0" },
        { cle: "ASSIGNEE", libelle: "Assignée", couleur: "#F59E0B" },
        { cle: "EN_COURS", libelle: "En cours", couleur: "#118C93" },
        { cle: "TERMINEE", libelle: "Terminée", couleur: "#22A10A" },
        { cle: "ANNULEE",  libelle: "Annulée",  couleur: "#9AA5B1" }
    ];

    const CATEGORIES = [
        { cle: "RESEAU",   libelle: "Réseau",   couleur: "#0B4F9E" },
        { cle: "MATERIEL", libelle: "Matériel", couleur: "#118C93" },
        { cle: "LOGICIEL", libelle: "Logiciel", couleur: "#6D4AE0" }
    ];

    const PRIORITES = [
        { cle: "CRITIQUE", libelle: "Critique", couleur: "#DC2626" },
        { cle: "HAUTE",    libelle: "Haute",    couleur: "#F59E0B" },
        { cle: "NORMALE",  libelle: "Normale",  couleur: "#1480C0" },
        { cle: "BASSE",    libelle: "Basse",    couleur: "#9AA5B1" }
    ];

    // ---- Outils ----
    function cle(valeur) {
        return String(valeur).normalize("NFD").replace(/[\u0300-\u036f]/g, "")
            .toUpperCase().replace(/[\s-]+/g, "_");
    }

    function nombre(valeur) {
        const n = Number(valeur);
        return Number.isFinite(n) ? n : 0;
    }

    function compter(objet) {
        const resultat = {};
        Object.keys(objet || {}).forEach((k) => { resultat[cle(k)] = nombre(objet[k]); });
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
        bloc.append(el("strong", "", titre), document.createTextNode(texte));
        conteneur.appendChild(bloc);
    }

    // ---- Adaptateur : convertit la réponse de l'API en objet interne ----
function normaliser(brut) {
    return {
        total: brut.total ?? 0,
        pending: brut.pending ?? 0,
        finished: brut.finished ?? 0,

        byStatus: compter(brut.byStatus),
        byCategory: compter(brut.byCategory),
        byPriority: compter(brut.byPriority),

        averageResolutionDays: brut.averageResolutionDays ?? null,
        onTimeRate: brut.onTimeRate ?? null,

        hoursByTechnician: brut.hoursByTechnician ?? {},
        topFailingEquipments: brut.topFailingEquipments ?? {}
    };
}

    // ---- Anneau (SVG) ----
    function afficherAnneau(conteneur, definitions, valeurs, total, libelleTotal) {
        vider(conteneur);

        if (total === 0) {
            etatVide(conteneur, "Aucune demande pour le moment",
                "Les demandes apparaîtront ici dès qu'elles seront créées.");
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
            c.setAttribute("stroke-dasharray", part + " " + (100 - part));
            c.setAttribute("stroke-dashoffset", String(-decalage));
            svg.appendChild(c);

            decalage += part;
        });

        const donut = el("div", "donut");
        const centre = el("div", "donut-center");
        centre.append(el("strong", "", String(total)), el("span", "", libelleTotal));
        donut.append(svg, centre);

        const legende = el("ul", "legend");
        definitions.forEach((d) => {
            const li = el("li");
            const point = el("span", "dot");
            point.style.background = d.couleur;
            li.append(point, el("span", "", d.libelle), el("span", "count", String(valeurs[d.cle] || 0)));
            legende.appendChild(li);
        });

        const enveloppe = el("div", "donut-wrap");
        enveloppe.append(donut, legende);
        conteneur.appendChild(enveloppe);
    }

    // ---- Barres horizontales ----
    function afficherBarres(conteneur, lignes, messageVide) {
        vider(conteneur);

        const maximum = Math.max(0, ...lignes.map((l) => l.valeur));

        if (lignes.length === 0 || maximum === 0) {
            etatVide(conteneur, "Pas encore de données", messageVide);
            return;
        }

        const liste = el("ul", "bars");

        lignes.forEach((l) => {
            const li = el("li");
            const haut = el("div", "bar-row-top");
            haut.append(el("span", "", l.libelle), el("span", "", l.texteValeur));

            const piste = el("div", "bar-track");
            const remplissage = el("div", "bar-fill");
            remplissage.style.width = (l.valeur / maximum) * 100 + "%";
            if (l.couleur) remplissage.style.background = l.couleur;
            piste.appendChild(remplissage);

            li.append(haut, piste);
            liste.appendChild(li);
        });

        conteneur.appendChild(liste);
    }

    // ---- Affichage complet ----
    function afficher(s) {
        const enAttente = s.byStatus.OUVERTE || 0;

        $("kpiTotal").textContent = s.total;
        $("kpiAttente").textContent = enAttente;
        $("kpiEnCours").textContent = s.byStatus.EN_COURS || 0;
        $("kpiDelai").textContent = s.averageResolutionDays == null ? "–" : s.averageResolutionDays + " j";

        afficherAnneau($("statutBox"), STATUTS, s.byStatus, s.total, "au total");

        // Respect des délais
        const delais = $("delaisBox");
        if (s.onTimeRate == null) {
            etatVide(delais, "Pas encore de mesure",
                "Le taux apparaîtra quand des interventions seront terminées.");
        } else {
            afficherBarres(delais, [{
                libelle: "Interventions terminées dans le délai",
                valeur: s.onTimeRate,
                texteValeur: s.onTimeRate + " %",
                couleur: "#22A10A"
            }], "");
        }

        afficherBarres($("categorieBox"),
            CATEGORIES.map((d) => ({
                libelle: d.libelle, couleur: d.couleur,
                valeur: s.byCategory[d.cle] || 0,
                texteValeur: String(s.byCategory[d.cle] || 0)
            })), "Aucune demande classée par catégorie.");

        afficherBarres($("prioriteBox"),
            PRIORITES.map((d) => ({
                libelle: d.libelle, couleur: d.couleur,
                valeur: s.byPriority[d.cle] || 0,
                texteValeur: String(s.byPriority[d.cle] || 0)
            })), "Aucune demande classée par priorité.");

        afficherBarres($("chargeBox"),
            Object.entries(s.hoursByTechnician).map(([id, heures]) => ({
                libelle: "Technicien " + id,
                valeur: nombre(heures),
                texteValeur: nombre(heures) + " h"
            })), "Aucune intervention n'est encore affectée.");


        // Équipements les plus souvent en panne
        const pannes = $("pannesBox");
        const equipements = Object.entries(s.topFailingEquipments);

        if (equipements.length === 0) {
            etatVide(
                pannes,
                "Aucune panne enregistrée",
                "Les équipements concernés apparaîtront ici."
            );
        } else {
            vider(pannes);

            const liste = el("ul", "rank-list");

            equipements.forEach(([designation, nombrePannes]) => {
                const li = el("li");

                li.append(
                    el("span", "", designation),
                    el("strong", "", String(nombre(nombrePannes)))
                );

                liste.appendChild(li);
            });

            pannes.appendChild(liste);
        }

        // Demandes en attente
        const attente = $("attenteBox");

        if (s.pending === 0) {
            etatVide(
                attente,
                "Aucune demande en attente",
                "Toutes les demandes sont prises en charge."
            );
        } else {
            etatVide(
                attente,
                s.pending + " demande(s) en attente",
                "Le détail des demandes nécessite une liste fournie par le Back-end."
            );
        }

    // ---- Etat « données indisponibles » ----
    function afficherIndisponible() {
        $("kpiTotal").textContent = "–";
        $("kpiAttente").textContent = "–";
        $("kpiEnCours").textContent = "–";
        $("kpiDelai").textContent = "–";

        ["statutBox", "delaisBox", "categorieBox", "prioriteBox", "chargeBox", "pannesBox", "attenteBox"]
            .forEach((id) => etatVide($(id), "Données indisponibles", "Actualisez la page quand le serveur répond."));
    }

    // ---- Chargement ----
    async function charger() {
        const bouton = $("refreshBtn");
        const banniere = $("banner");

        bouton.disabled = true;
        banniere.hidden = true;
        $("updateInfo").textContent = "Chargement des données…";

        try {
            const brut = await api.get(ENDPOINTS.statistiques);
            afficher(normaliser(brut));
            $("updateInfo").textContent =
                "Dernière mise à jour à " + new Date().toLocaleTimeString("fr-FR", { hour: "2-digit", minute: "2-digit" });
        } catch (err) {
            afficherIndisponible();
            banniere.textContent = err.message;
            banniere.hidden = false;
            $("updateInfo").textContent = "Les données n'ont pas pu être chargées.";
        } finally {
            bouton.disabled = false;
        }
    }

    $("refreshBtn").addEventListener("click", charger);
    charger();

})();
