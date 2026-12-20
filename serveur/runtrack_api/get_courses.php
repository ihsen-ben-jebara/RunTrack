<?php
// GET email → courses de ce coureur, ou de tout le monde si c'est le coach (admin)
require "config.php";

$email = isset($_GET["email"]) ? $_GET["email"] : "";

$query = $db->prepare("SELECT role FROM users WHERE email = ?");
$query->execute(array($email));
$role = $query->fetchColumn();

$colonnes = "uuid, email, defi_uuid, distance_m, duree_s, reussie, lat, lng, date_ms";
if ($role === "admin") {
    $query = $db->prepare("SELECT $colonnes FROM courses");
    $query->execute();
} else {
    $query = $db->prepare("SELECT $colonnes FROM courses WHERE email = ?");
    $query->execute(array($email));
}
echo json_encode($query->fetchAll(PDO::FETCH_ASSOC));
