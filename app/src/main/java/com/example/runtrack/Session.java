package com.example.runtrack;

import android.content.Context;
import android.content.SharedPreferences;

/** Mémorise l'utilisateur connecté (SharedPreferences) pour ne pas redemander la connexion. */
public class Session {

    private static final String PREFS = "session";
    private static final String CLE_EMAIL = "email";

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static void connecter(Context context, String email) {
        prefs(context).edit().putString(CLE_EMAIL, email).apply();
    }

    public static String getEmail(Context context) {
        return prefs(context).getString(CLE_EMAIL, null);
    }

    public static void deconnecter(Context context) {
        prefs(context).edit().remove(CLE_EMAIL).apply();
    }
}
