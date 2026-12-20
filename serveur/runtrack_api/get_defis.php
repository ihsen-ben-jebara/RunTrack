<?php
// GET → tous les défis
require "config.php";

$query = $db->prepare("SELECT uuid, nom, distance_m, duree_min FROM defis ORDER BY distance_m");
$query->execute();
echo json_encode($query->fetchAll(PDO::FETCH_ASSOC));
