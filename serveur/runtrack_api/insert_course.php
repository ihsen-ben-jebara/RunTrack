<?php
// POST uuid, email, defi_uuid, distance_m, duree_s, reussie, [lat, lng], date_ms
// → ajoute la course (ignorée si l'uuid existe déjà). lat/lng absents si pas de signal GPS.
require "config.php";

$lat = isset($_POST["lat"]) ? (float) $_POST["lat"] : null;
$lng = isset($_POST["lng"]) ? (float) $_POST["lng"] : null;

$query = $db->prepare("INSERT IGNORE INTO courses (uuid, email, defi_uuid, distance_m, duree_s, reussie, lat, lng, date_ms)"
    . " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)");
$query->execute(array(
    parametre("uuid"),
    parametre("email"),
    parametre("defi_uuid"),
    (int) parametre("distance_m"),
    (int) parametre("duree_s"),
    (int) parametre("reussie"),
    $lat,
    $lng,
    parametre("date_ms")
));
succes();
