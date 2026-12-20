package com.example.runtrack;

import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.UUID;

/** Requêtes de la table Courses : une tentative de défi enregistrée par le GPS. */
public class TableCourses {

    /** Ordres de tri, dans le même ordre que le tableau R.array.tris. */
    private static final String[] ORDRES = {
            "c.date_ms DESC",
            "c.date_ms ASC",
            "c.distance_m DESC",
            "c.duree_s ASC"
    };

    public static void create(SQLiteDatabase bdd) {
        bdd.execSQL("CREATE TABLE Courses (" +
                "_id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "uuid TEXT NOT NULL UNIQUE," +
                "email TEXT NOT NULL," +         // coureur
                "defi_uuid TEXT NOT NULL," +
                "distance_m INTEGER NOT NULL," + // distance mesurée par le GPS
                "duree_s INTEGER NOT NULL," +    // temps couru, en secondes
                "reussie INTEGER NOT NULL," +    // 1 = distance atteinte dans le temps limite
                "lat REAL," +                    // point de départ (null si pas de signal GPS)
                "lng REAL," +
                "date_ms INTEGER NOT NULL," +
                "synced INTEGER NOT NULL)");
    }

    public static void drop(SQLiteDatabase bdd) {
        bdd.execSQL("DROP TABLE IF EXISTS Courses");
    }

    public static void insert(SQLiteDatabase bdd, String email, String defiUuid, int distanceM,
                              int dureeS, boolean reussie, Double lat, Double lng, long dateMs) {
        bdd.execSQL("INSERT INTO Courses VALUES (null, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0)",
                new Object[]{UUID.randomUUID().toString(), email, defiUuid, distanceM, dureeS,
                        reussie ? 1 : 0, lat, lng, dateMs});
    }

    /** Course reçue du serveur. Retourne -1 si on l'avait déjà. */
    public static long insertDepuisServeur(SQLiteDatabase bdd, ContentValues valeurs) {
        valeurs.put("synced", 1);
        return bdd.insertWithOnConflict("Courses", null, valeurs, SQLiteDatabase.CONFLICT_IGNORE);
    }

    /** Mètres parcourus par ce coureur depuis debutMs. */
    public static int metresDepuis(SQLiteDatabase bdd, String email, long debutMs) {
        Cursor cursor = bdd.rawQuery(
                "SELECT COALESCE(SUM(distance_m), 0) FROM Courses WHERE email=? AND date_ms>=?",
                new String[]{email, Long.toString(debutMs)});
        try {
            return cursor.moveToFirst() ? cursor.getInt(0) : 0;
        } finally {
            cursor.close();
        }
    }

    /**
     * Liste triée et filtrée. Colonnes : _id, defi, details, distance_m.
     *
     * @param email    null = courses de tous les coureurs (coach)
     * @param defiUuid null = tous les défis
     * @param resultat 0 = toutes, 1 = réussies, 2 = non réussies (R.array.resultats)
     * @param ordre    index dans R.array.tris
     */
    public static Cursor getListe(SQLiteDatabase bdd, String email, String defiUuid,
                                  int resultat, int ordre) {
        String details = "printf('%.2f km en %d:%02d', c.distance_m / 1000.0, c.duree_s / 60, c.duree_s % 60)"
                + " || CASE WHEN c.reussie = 1 THEN ' — réussi' ELSE ' — non réussi' END"
                + " || ' — ' || strftime('%d/%m/%Y %H:%M', c.date_ms / 1000, 'unixepoch', 'localtime')";
        if (email == null) {
            details += " || ' — ' || c.email";
        }
        String sql = "SELECT c._id, COALESCE(d.nom, 'Défi inconnu') AS defi, "
                + details + " AS details, c.distance_m "
                + "FROM Courses c LEFT JOIN Defis d ON d.uuid = c.defi_uuid WHERE 1=1";
        ArrayList<String> args = new ArrayList<>();
        if (email != null) {
            sql += " AND c.email=?";
            args.add(email);
        }
        if (defiUuid != null) {
            sql += " AND c.defi_uuid=?";
            args.add(defiUuid);
        }
        if (resultat == 1) sql += " AND c.reussie=1";
        if (resultat == 2) sql += " AND c.reussie=0";
        sql += " ORDER BY " + ORDRES[ordre];
        return bdd.rawQuery(sql, args.toArray(new String[0]));
    }

    /** Point de départ {lat, lng} de la course, ou null si le GPS n'en avait pas. */
    public static double[] getDepart(SQLiteDatabase bdd, long id) {
        Cursor cursor = bdd.rawQuery("SELECT lat, lng FROM Courses WHERE _id=? AND lat IS NOT NULL",
                new String[]{Long.toString(id)});
        try {
            return cursor.moveToFirst() ? new double[]{cursor.getDouble(0), cursor.getDouble(1)} : null;
        } finally {
            cursor.close();
        }
    }

    public static ArrayList<ContentValues> getNonSynchro(SQLiteDatabase bdd) {
        ArrayList<ContentValues> liste = new ArrayList<>();
        Cursor cursor = bdd.rawQuery("SELECT uuid, email, defi_uuid, distance_m, duree_s, reussie, "
                + "lat, lng, date_ms FROM Courses WHERE synced=0", null);
        try {
            while (cursor.moveToNext()) {
                ContentValues params = new ContentValues();
                params.put("uuid", cursor.getString(0));
                params.put("email", cursor.getString(1));
                params.put("defi_uuid", cursor.getString(2));
                params.put("distance_m", cursor.getInt(3));
                params.put("duree_s", cursor.getInt(4));
                params.put("reussie", cursor.getInt(5));
                if (!cursor.isNull(6)) {   // position facultative
                    params.put("lat", cursor.getDouble(6));
                    params.put("lng", cursor.getDouble(7));
                }
                params.put("date_ms", cursor.getLong(8));
                liste.add(params);
            }
        } finally {
            cursor.close();
        }
        return liste;
    }

    public static void marquerSynchro(SQLiteDatabase bdd, String uuid) {
        bdd.execSQL("UPDATE Courses SET synced=1 WHERE uuid=?", new Object[]{uuid});
    }
}
