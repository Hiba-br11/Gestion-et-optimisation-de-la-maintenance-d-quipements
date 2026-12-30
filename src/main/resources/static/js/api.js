"use strict";

/*
 * Tous les appels à l'API passent par ce fichier.
 * Quand une route du backend change, on la modifie ici, une seule fois.
 * Les routes marquées "à confirmer" n'ont pas encore été vérifiées avec le backend.
 */
const ENDPOINTS = {
    deconnexion:  "/api/auth/logout",
    statistiques: "/api/statistiques",
    equipements:  "/api/equipements",
    techniciens:  "/api/techniciens",
    demandes:     "/api/demandes",
    planning:     "/api/planning",
    utilisateurs: "/api/utilisateurs",

    // Comptes rendus
    terminerDemande: (id) => `/api/demandes/${id}/terminer`,

    // Indisponibilités
    indisponibilites: (technicienId) =>
        `/api/techniciens/${technicienId}/indisponibilites`,

    supprimerIndisponibilite: (technicienId, indispoId) =>
        `/api/techniciens/${technicienId}/indisponibilites/${indispoId}`
};

const CLE_SESSION = "maintit_user";

class ApiError extends Error {
    constructor(statut, message, donnees) {
        super(message);
        this.statut = statut;
        this.donnees = donnees;
    }
}

function messageParDefaut(statut) {
    switch (statut) {
        case 400: return "Certaines informations sont invalides.";
        case 403: return "Votre rôle ne permet pas cette action.";
        case 404: return "Cette donnée n'est pas encore disponible sur le serveur.";
        case 409: return "Cette opération entre en conflit avec une règle de gestion.";
        default:  return statut >= 500
                    ? "Le serveur a rencontré une erreur."
                    : "La requête a échoué (code " + statut + ").";
    }
}

async function requete(url, { method = "GET", body } = {}) {
    const options = {
        method,
        headers: { "Accept": "application/json" },
        credentials: "same-origin"
    };

    if (body !== undefined) {
        options.headers["Content-Type"] = "application/json";
        options.body = JSON.stringify(body);
    }

    let reponse;

    try {
        reponse = await fetch(url, options);
    } catch (e) {
        throw new ApiError(0, "Serveur injoignable. Vérifiez qu'il est démarré.");
    }

    // Session absente ou expirée : retour à la connexion
    if (reponse.status === 401) {
        sessionStorage.removeItem(CLE_SESSION);
        window.location.replace("/connexion");
        throw new ApiError(401, "Session expirée.");
    }

    let donnees = null;
    const texte = await reponse.text();

    if (texte) {
        try {
            donnees = JSON.parse(texte);
        } catch (e) {
            donnees = texte;
        }
    }

    if (!reponse.ok) {
        const message = (donnees && (donnees.message || donnees.erreur)) || messageParDefaut(reponse.status);
        throw new ApiError(reponse.status, message, donnees);
    }

    return donnees;
}

const api = {
    get:    (url)       => requete(url),
    post:   (url, body) => requete(url, { method: "POST", body }),
    put:    (url, body) => requete(url, { method: "PUT", body }),
    patch:  (url, body) => requete(url, { method: "PATCH", body }),
    delete: (url)       => requete(url, { method: "DELETE" })
};
