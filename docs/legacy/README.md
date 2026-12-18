# Legacy sécurité — spécification historique

`auth_rbac.php.txt` est l’ancienne implémentation PHP d’authentification et de contrôle d’accès d’Eya.

Ce fichier est conservé uniquement comme **spécification historique non exécutable**. Il ne doit pas être déployé, interprété par PHP ni référencé par l’application Spring Boot.

Les règles ont été portées côté Java dans :

- `tn.enetcom.maintenance.config.SecurityConfig` (session `JSESSIONID`, RBAC, 401/403) ;
- `tn.enetcom.maintenance.service.AuthService` (BCrypt, changement d’identifiant de session) ;
- `tn.enetcom.maintenance.controller.AuthController` (`/api/auth/login`, `/api/auth/register`, `/api/auth/logout`) ;
- `tn.enetcom.maintenance.config.RoleConverter` (mapping `RESPONSABLE` ↔ `responsable_maintenance`).

Règles historiques conservées : visibilité par rôle (responsable = tout, technicien = ses affectations, demandeur = ses demandes), affectation réservée au responsable, compte rendu réservé au technicien affecté, clôture réservée au responsable avec compte rendu obligatoire.
