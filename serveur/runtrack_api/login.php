<?php
// POST email, mdp (SHA-256) → profil de l'utilisateur
require "config.php";

$email = parametre("email");
$mdp   = parametre("mdp");

$query = $db->prepare("SELECT nom, role, objectif, mdp FROM users WHERE email = ?");
$query->execute(array($email));
$u = $query->fetch(PDO::FETCH_ASSOC);

if (!$u || !hash_equals($u["mdp"], $mdp)) {
    echec("Email ou mot de passe incorrect");
}
succes(array("nom" => $u["nom"], "role" => $u["role"], "objectif" => (int) $u["objectif"]));
