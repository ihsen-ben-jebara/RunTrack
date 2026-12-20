<?php
// Connexion MySQL par PDO (cours §6.5.3). Valeurs par défaut de XAMPP.
$hostname = "localhost";
$dbname   = "runtrack";
$login    = "root";
$passwd   = "";

header("Content-Type: application/json; charset=utf-8");

function succes($donnees = array()) {
    echo json_encode(array_merge(array("ok" => true), $donnees));
    exit;
}

function echec($message) {
    echo json_encode(array("ok" => false, "erreur" => $message));
    exit;
}

// Paramètre POST obligatoire
function parametre($nom) {
    if (!isset($_POST[$nom]) || $_POST[$nom] === "") {
        echec("Paramètre manquant : " . $nom);
    }
    return $_POST[$nom];
}

try {
    $db = new PDO("mysql:host=$hostname;dbname=$dbname;charset=utf8mb4", $login, $passwd);
    $db->setAttribute(PDO::ATTR_ERRMODE, PDO::ERRMODE_EXCEPTION);
} catch (PDOException $e) {
    echec("Base de données inaccessible");
}
