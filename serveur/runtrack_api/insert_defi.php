<?php
// POST uuid, nom, distance_m, duree_min → ajoute le défi (ignoré si l'uuid existe déjà)
require "config.php";

$query = $db->prepare("INSERT IGNORE INTO defis (uuid, nom, distance_m, duree_min) VALUES (?, ?, ?, ?)");
$query->execute(array(
    parametre("uuid"),
    parametre("nom"),
    (int) parametre("distance_m"),
    (int) parametre("duree_min")
));
succes();
