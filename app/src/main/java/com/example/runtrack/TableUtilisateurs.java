package com.example.runtrack;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;

/** Requêtes de la table Utilisateurs (modèle TablePlanetes du cours). */
public class TableUtilisateurs {

    public static void create(SQLiteDatabase bdd) {
        bdd.execSQL("CREATE TABLE Utilisateurs (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "nom TEXT NOT NULL," +
                "email TEXT NOT NULL UNIQUE," +
                "mdp TEXT NOT NULL," +          // empreinte SHA-256, jamais le mot de passe en clair
                "role TEXT NOT NULL," +         // 'admin' (coach) ou 'coureur'
                "objectif INTEGER NOT NULL," +  // préférence : objectif en km par semaine
                "synced INTEGER NOT NULL)");    // 1 = déjà envoyé au serveur
    }

    public static void drop(SQLiteDatabase bdd) {
        bdd.execSQL("DROP TABLE IF EXISTS Utilisateurs");
    }

    /** Ajoute l'utilisateur, ou le remplace s'il existe déjà (même email). */
    public static void insert(SQLiteDatabase bdd, String nom, String email, String mdp,
                              String role, int objectif, boolean synced) {
        bdd.execSQL("INSERT OR REPLACE INTO Utilisateurs VALUES (null, ?, ?, ?, ?, ?, ?)",
                new Object[]{nom, email, mdp, role, objectif, synced ? 1 : 0});
    }

    public static boolean existe(SQLiteDatabase bdd, String email) {
        Cursor cursor = bdd.rawQuery("SELECT COUNT(*) FROM Utilisateurs WHERE email=?",
                new String[]{email});
        try {
            return cursor.moveToFirst() && cursor.getInt(0) > 0;
        } finally {
            cursor.close();
        }
    }

    /** Retourne l'utilisateur si email + mot de passe sont bons, sinon null. */
    public static Utilisateur connexion(SQLiteDatabase bdd, String email, String mdp) {
        return lire(bdd.rawQuery(
                "SELECT nom, email, role, objectif FROM Utilisateurs WHERE email=? AND mdp=?",
                new String[]{email, mdp}));
    }

    public static Utilisateur get(SQLiteDatabase bdd, String email) {
        if (email == null) return null;
        return lire(bdd.rawQuery(
                "SELECT nom, email, role, objectif FROM Utilisateurs WHERE email=?",
                new String[]{email}));
    }

    private static Utilisateur lire(Cursor cursor) {
        try {
            if (cursor.moveToFirst()) {
                return new Utilisateur(cursor.getString(0), cursor.getString(1),
                        cursor.getString(2), cursor.getInt(3));
            }
            return null;
        } finally {
            cursor.close();
        }
    }

    /** Modifie le profil ; il sera renvoyé au serveur à la prochaine synchronisation. */
    public static void updateProfil(SQLiteDatabase bdd, String email, String nom, int objectif) {
        bdd.execSQL("UPDATE Utilisateurs SET nom=?, objectif=?, synced=0 WHERE email=?",
                new Object[]{nom, objectif, email});
    }

    /** Utilisateurs pas encore envoyés au serveur (paramètres prêts pour save_user.php). */
    public static ArrayList<ContentValues> getNonSynchro(SQLiteDatabase bdd) {
        ArrayList<ContentValues> liste = new ArrayList<>();
        Cursor cursor = bdd.rawQuery(
                "SELECT nom, email, mdp, objectif FROM Utilisateurs WHERE synced=0", null);
        try {
            while (cursor.moveToNext()) {
                ContentValues params = new ContentValues();
                params.put("nom", cursor.getString(0));
                params.put("email", cursor.getString(1));
                params.put("mdp", cursor.getString(2));
                params.put("objectif", cursor.getInt(3));
                liste.add(params);
            }
        } finally {
            cursor.close();
        }
        return liste;
    }

    public static void marquerSynchro(SQLiteDatabase bdd, String email) {
        bdd.execSQL("UPDATE Utilisateurs SET synced=1 WHERE email=?", new Object[]{email});
    }
}
