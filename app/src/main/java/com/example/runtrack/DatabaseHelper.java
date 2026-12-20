package com.example.runtrack;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

/**
 * Helper SQLite (cours ch. SQLite §6.2.21).
 * Une seule instance pour toute l'application, car la synchronisation
 * utilise la base depuis un Thread en arrière-plan.
 */
public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "runtrack.db";
    private static final int DB_VERSION = 1;

    private static DatabaseHelper instance;

    public static synchronized SQLiteDatabase getBdd(Context context) {
        if (instance == null) {
            instance = new DatabaseHelper(context.getApplicationContext());
        }
        return instance.getWritableDatabase();
    }

    private DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase bdd) {
        TableUtilisateurs.create(bdd);
        TableDefis.create(bdd);
        TableCourses.create(bdd);

        // Mêmes données de départ que serveur/base.sql
        TableUtilisateurs.insert(bdd, "Coach", "coach@runtrack.tn",
                Securite.sha256("admin123"), "admin", 20, true);
        TableDefis.insertDepuisServeur(bdd, "defi-demo", "Sprint démo", 200, 3);
        TableDefis.insertDepuisServeur(bdd, "defi-2km", "Footing 2 km", 2000, 20);
        TableDefis.insertDepuisServeur(bdd, "defi-5km", "5 km", 5000, 40);
    }

    @Override
    public void onUpgrade(SQLiteDatabase bdd, int oldVersion, int newVersion) {
        TableCourses.drop(bdd);
        TableDefis.drop(bdd);
        TableUtilisateurs.drop(bdd);
        onCreate(bdd);
    }
}
