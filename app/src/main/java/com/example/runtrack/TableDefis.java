package com.example.runtrack;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.UUID;

/** Requêtes de la table Defis : distance à parcourir en un temps limité. Créés par le coach. */
public class TableDefis {

    public static void create(SQLiteDatabase bdd) {
        bdd.execSQL("CREATE TABLE Defis (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "uuid TEXT NOT NULL UNIQUE," +       // identifiant commun local / serveur
                "nom TEXT NOT NULL," +
                "distance_m INTEGER NOT NULL," +     // distance à parcourir, en mètres
                "duree_min INTEGER NOT NULL," +      // temps limite, en minutes
                "synced INTEGER NOT NULL)");
    }

    public static void drop(SQLiteDatabase bdd) {
        bdd.execSQL("DROP TABLE IF EXISTS Defis");
    }

    /** Nouveau défi créé sur ce téléphone (pas encore sur le serveur). */
    public static void insert(SQLiteDatabase bdd, String nom, int distanceM, int dureeMin) {
        bdd.execSQL("INSERT INTO Defis VALUES (null, ?, ?, ?, ?, 0)",
                new Object[]{UUID.randomUUID().toString(), nom, distanceM, dureeMin});
    }

    /** Défi reçu du serveur. Retourne -1 si on l'avait déjà. */
    public static long insertDepuisServeur(SQLiteDatabase bdd, String uuid, String nom,
                                           int distanceM, int dureeMin) {
        ContentValues valeurs = new ContentValues();
        valeurs.put("uuid", uuid);
        valeurs.put("nom", nom);
        valeurs.put("distance_m", distanceM);
        valeurs.put("duree_min", dureeMin);
        valeurs.put("synced", 1);
        return bdd.insertWithOnConflict("Defis", null, valeurs, SQLiteDatabase.CONFLICT_IGNORE);
    }

    public static boolean existe(SQLiteDatabase bdd, String nom) {
        Cursor cursor = bdd.rawQuery(
                "SELECT COUNT(*) FROM Defis WHERE nom=? COLLATE NOCASE", new String[]{nom});
        try {
            return cursor.moveToFirst() && cursor.getInt(0) > 0;
        } finally {
            cursor.close();
        }
    }

    /**
     * Colonnes : _id, uuid, nom, distance_m, duree_min, details ("5.00 km en 40 min"),
     * triées par distance. À fermer par l'appelant ou l'adaptateur.
     */
    public static Cursor getAll(SQLiteDatabase bdd) {
        return bdd.rawQuery("SELECT _id, uuid, nom, distance_m, duree_min, "
                + "printf('%.2f km en %d min', distance_m / 1000.0, duree_min) AS details "
                + "FROM Defis ORDER BY distance_m", null);
    }

    public static ArrayList<ContentValues> getNonSynchro(SQLiteDatabase bdd) {
        ArrayList<ContentValues> liste = new ArrayList<>();
        Cursor cursor = bdd.rawQuery(
                "SELECT uuid, nom, distance_m, duree_min FROM Defis WHERE synced=0", null);
        try {
            while (cursor.moveToNext()) {
                ContentValues params = new ContentValues();
                params.put("uuid", cursor.getString(0));
                params.put("nom", cursor.getString(1));
                params.put("distance_m", cursor.getInt(2));
                params.put("duree_min", cursor.getInt(3));
                liste.add(params);
            }
        } finally {
            cursor.close();
        }
        return liste;
    }

    public static void marquerSynchro(SQLiteDatabase bdd, String uuid) {
        bdd.execSQL("UPDATE Defis SET synced=1 WHERE uuid=?", new Object[]{uuid});
    }
}
