<?php
// POST nom, email, mdp, objectif → crée le compte (rôle coureur) ou met à jour le profil
require "config.php";

$nom      = parametre("nom");
$email    = parametre("email");
$mdp      = parametre("mdp");
$objectif = (int) parametre("objectif");

$query = $db->prepare("SELECT mdp FROM users WHERE email = ?");
$query->execute(array($email));
$u = $query->fetch(PDO::FETCH_ASSOC);

if (!$u) {
    // Le rôle n'est jamais choisi par l'application : un nouveau compte est toujours coureur
    $query = $db->prepare("INSERT INTO users (nom, email, mdp, role, objectif) VALUES (?, ?, ?, 'coureur', ?)");
    $query->execute(array($nom, $email, $mdp, $objectif));
} elseif (hash_equals($u["mdp"], $mdp)) {
    $query = $db->prepare("UPDATE users SET nom = ?, objectif = ? WHERE email = ?");
    $query->execute(array($nom, $objectif, $email));
} else {
    echec("Email déjà utilisé sur le serveur");
}
succes();
