<?php


declare(strict_types=1);


function getDbConnection(): PDO
{
    $dsn = 'mysql:host=127.0.0.1;dbname=maintenance_equipements;charset=utf8mb4';
    return new PDO($dsn, 'root', '', [
        PDO::ATTR_ERRMODE => PDO::ERRMODE_EXCEPTION,
        PDO::ATTR_DEFAULT_FETCH_MODE => PDO::FETCH_ASSOC,
        PDO::ATTR_EMULATE_PREPARES => false,
    ]);
}


function startSecureSession(): void
{
    if (session_status() === PHP_SESSION_NONE) {
        session_set_cookie_params([
            'lifetime' => 0,
            'path' => '/',
            'httponly' => true,
            'samesite' => 'Lax',
        ]);
        session_start();
    }
}


function authenticateUser(PDO $pdo, string $identifiant, string $motDePasse): ?array
{
    $stmt = $pdo->prepare(
        'SELECT id, nom_complet, identifiant_connexion, mot_de_passe_hash, role
         FROM utilisateurs
         WHERE identifiant_connexion = :identifiant
         LIMIT 1'
    );
    $stmt->execute([':identifiant' => trim($identifiant)]);
    $user = $stmt->fetch();

    if (!$user || !password_verify($motDePasse, $user['mot_de_passe_hash'])) {
        return null;
    }

    startSecureSession();
    session_regenerate_id(true);

    $_SESSION['user'] = [
        'id' => (int) $user['id'],
        'nom_complet' => $user['nom_complet'],
        'identifiant_connexion' => $user['identifiant_connexion'],
        'role' => $user['role'],
    ];

    return $_SESSION['user'];
}


function logoutUser(): void
{
    startSecureSession();
    $_SESSION = [];

    if (ini_get('session.use_cookies')) {
        $params = session_get_cookie_params();
        setcookie(
            session_name(),
            '',
            time() - 42000,
            $params['path'],
            $params['domain'],
            $params['secure'],
            $params['httponly']
        );
    }

    session_destroy();
}


function getCurrentUser(): ?array
{
    startSecureSession();
    return $_SESSION['user'] ?? null;
}


function requireRole(array $allowedRoles): array
{
    $user = getCurrentUser();
    if (!$user) {
        http_response_code(401);
        throw new RuntimeException('Authentification requise.');
    }

    if (!in_array($user['role'], $allowedRoles, true)) {
        http_response_code(403);
        throw new RuntimeException('Accès refusé pour le rôle : ' . $user['role']);
    }

    return $user;
}
function assertUserRole(array $user, array $allowedRoles): void
{
    $role = $user['role'] ?? '';
    if (!in_array($role, $allowedRoles, true)) {
        http_response_code(403);
        throw new RuntimeException('Accès refusé pour le rôle : ' . $role);
    }
}


function getVisibleDemandes(PDO $pdo, array $user): array
{
    if ($user['role'] === 'responsable_maintenance') {
        $stmt = $pdo->query(
            'SELECT d.id, d.code_demande, d.categorie, d.priorite, d.duree_estimee_h,
                    d.statut, d.date_signalement, d.date_planifiee, d.date_fin,
                    e.designation AS equipement, u_dem.nom_complet AS demandeur,
                    u_tech.nom_complet AS technicien
             FROM demandes d
             JOIN equipements e ON e.id = d.equipement_id
             JOIN utilisateurs u_dem ON u_dem.id = d.demandeur_id
             LEFT JOIN utilisateurs u_tech ON u_tech.id = d.technicien_id
             ORDER BY d.id'
        );
        return $stmt->fetchAll();
    }

    if ($user['role'] === 'technicien') {
        $stmt = $pdo->prepare(
            'SELECT d.id, d.code_demande, d.categorie, d.priorite, d.duree_estimee_h,
                    d.statut, d.date_signalement, d.date_planifiee, d.date_fin,
                    e.designation AS equipement, u_dem.nom_complet AS demandeur
             FROM demandes d
             JOIN equipements e ON e.id = d.equipement_id
             JOIN utilisateurs u_dem ON u_dem.id = d.demandeur_id
             WHERE d.technicien_id = :user_id
             ORDER BY d.date_planifiee, d.id'
        );
        $stmt->execute([':user_id' => (int) $user['id']]);
        return $stmt->fetchAll();
    }

    $stmt = $pdo->prepare(
        'SELECT d.id, d.code_demande, d.categorie, d.priorite, d.duree_estimee_h,
                d.statut, d.date_signalement, d.date_planifiee, d.date_fin,
                e.designation AS equipement
         FROM demandes d
         JOIN equipements e ON e.id = d.equipement_id
         WHERE d.demandeur_id = :user_id
         ORDER BY d.id'
    );
    $stmt->execute([':user_id' => (int) $user['id']]);
    return $stmt->fetchAll();
}


function findDemande(PDO $pdo, int|string $demandeRef): ?array
{
    if (is_int($demandeRef) || ctype_digit((string) $demandeRef)) {
        $stmt = $pdo->prepare('SELECT * FROM demandes WHERE id = :id LIMIT 1');
        $stmt->execute([':id' => (int) $demandeRef]);
    } else {
        $stmt = $pdo->prepare('SELECT * FROM demandes WHERE code_demande = :code LIMIT 1');
        $stmt->execute([':code' => strtoupper(trim((string) $demandeRef))]);
    }

    $demande = $stmt->fetch();
    return $demande ?: null;
}


function assertCanAssignDemande(PDO $pdo, array $user, int|string $demandeRef): array
{
    assertUserRole($user, ['responsable_maintenance']);

    $demande = findDemande($pdo, $demandeRef);
    if (!$demande) {
        http_response_code(404);
        throw new RuntimeException('Demande introuvable.');
    }

    if (in_array($demande['statut'], ['terminee', 'annulee'], true)) {
        http_response_code(409);
        throw new RuntimeException('Impossible d\'affecter une demande terminée ou annulée.');
    }

    return $demande;
}


function assertCanSubmitCompteRendu(PDO $pdo, array $user, int|string $demandeRef): array
{
    assertUserRole($user, ['technicien']);

    $demande = findDemande($pdo, $demandeRef);
    if (!$demande) {
        http_response_code(404);
        throw new RuntimeException('Demande introuvable.');
    }

    if ((int) $demande['technicien_id'] !== (int) $user['id']) {
        http_response_code(403);
        throw new RuntimeException('Accès refusé : cette demande n\'est pas affectée à ce technicien.');
    }

    if (!in_array($demande['statut'], ['assignee', 'en_cours'], true)) {
        http_response_code(409);
        throw new RuntimeException('Le compte rendu ne peut être saisi que sur une demande assignée ou en cours.');
    }

    return $demande;
}


function assertCanCloseDemande(PDO $pdo, array $user, int|string $demandeRef): array
{
    assertUserRole($user, ['responsable_maintenance']);

    $demande = findDemande($pdo, $demandeRef);
    if (!$demande) {
        http_response_code(404);
        throw new RuntimeException('Demande introuvable.');
    }

    if (in_array($demande['statut'], ['terminee', 'annulee'], true)) {
        http_response_code(409);
        throw new RuntimeException('La demande est déjà terminée ou annulée.');
    }

    $stmt = $pdo->prepare('SELECT id FROM comptes_rendus WHERE demande_id = :demande_id LIMIT 1');
    $stmt->execute([':demande_id' => (int) $demande['id']]);
    if (!$stmt->fetch()) {
        http_response_code(422);
        throw new RuntimeException('Impossible de clôturer : aucun compte rendu n\'a encore été enregistré.');
    }

    return $demande;
}