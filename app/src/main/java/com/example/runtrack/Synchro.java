package com.example.runtrack;

import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.net.URLEncoder;

/**
 * Synchronisation SQLite <-> MySQL.
 * 1. Envoi : chaque ligne locale avec synced=0 est envoyée en POST, puis marquée synced=1.
 * 2. Réception : on récupère en GET les défis et les courses du serveur ;
 *    l'uuid UNIQUE empêche les doublons des deux côtés.
 * Bloquant : à appeler depuis un Thread.
 */
public class Synchro {

    public static String executer(SQLiteDatabase bdd, String email) throws Exception {
        int envoyes = 0;
        int recus = 0;

        // 1. Envoi des données locales
        for (ContentValues params : TableUtilisateurs.getNonSynchro(bdd)) {
            try {
                Api.post("save_user.php", params);
                TableUtilisateurs.marquerSynchro(bdd, params.getAsString("email"));
                envoyes++;
            } catch (IOException e) {
                throw e;            // serveur injoignable : on arrête tout
            } catch (Exception e) {
                // refusé par le serveur (email déjà pris) : on passe au suivant
            }
        }
        for (ContentValues params : TableDefis.getNonSynchro(bdd)) {
            Api.post("insert_defi.php", params);
            TableDefis.marquerSynchro(bdd, params.getAsString("uuid"));
            envoyes++;
        }
        for (ContentValues params : TableCourses.getNonSynchro(bdd)) {
            Api.post("insert_course.php", params);
            TableCourses.marquerSynchro(bdd, params.getAsString("uuid"));
            envoyes++;
        }

        // 2. Réception (défis d'abord : les courses y font référence)
        JSONArray defis = new JSONArray(Api.get("get_defis.php", null));
        for (int i = 0; i < defis.length(); i++) {
            JSONObject d = defis.getJSONObject(i);
            if (TableDefis.insertDepuisServeur(bdd, d.getString("uuid"), d.getString("nom"),
                    d.getInt("distance_m"), d.getInt("duree_min")) != -1) {
                recus++;
            }
        }
        JSONArray courses = new JSONArray(
                Api.get("get_courses.php", "email=" + URLEncoder.encode(email, "UTF-8")));
        for (int i = 0; i < courses.length(); i++) {
            JSONObject c = courses.getJSONObject(i);
            ContentValues valeurs = new ContentValues();
            valeurs.put("uuid", c.getString("uuid"));
            valeurs.put("email", c.getString("email"));
            valeurs.put("defi_uuid", c.getString("defi_uuid"));
            valeurs.put("distance_m", c.getInt("distance_m"));
            valeurs.put("duree_s", c.getInt("duree_s"));
            valeurs.put("reussie", c.getInt("reussie"));
            if (!c.isNull("lat")) {
                valeurs.put("lat", c.getDouble("lat"));
                valeurs.put("lng", c.getDouble("lng"));
            }
            valeurs.put("date_ms", c.getLong("date_ms"));
            if (TableCourses.insertDepuisServeur(bdd, valeurs) != -1) {
                recus++;
            }
        }

        return "Synchronisé : " + envoyes + " envoyé(s), " + recus + " reçu(s)";
    }
}
