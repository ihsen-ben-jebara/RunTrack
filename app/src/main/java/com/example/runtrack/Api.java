package com.example.runtrack;

import android.content.ContentValues;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

/**
 * Appels aux scripts PHP (cours ch. WebServices §6.5) :
 * GET pour lire, POST pour écrire, réponses en JSON.
 * Ces méthodes bloquent : toujours les appeler depuis un Thread, jamais depuis l'interface.
 */
public class Api {

    // Émulateur Android : 10.0.2.2 désigne le PC qui fait tourner XAMPP.
    // Téléphone réel : remplacer par l'adresse IP du PC sur le Wi-Fi (ex. 192.168.1.10).
    public static final String BASE_URL = "http://10.0.2.2/runtrack_api/";

    private static final int DELAI_MS = 5000;

    /** GET script?parametres → texte JSON de la réponse. */
    public static String get(String script, String parametres) throws IOException {
        String url = BASE_URL + script;
        if (parametres != null) {
            url += "?" + parametres;
        }
        HttpURLConnection cnx = (HttpURLConnection) new URL(url).openConnection();
        cnx.setConnectTimeout(DELAI_MS);
        cnx.setReadTimeout(DELAI_MS);
        try {
            return lire(cnx);
        } finally {
            cnx.disconnect();
        }
    }

    /**
     * POST vers un script qui répond {"ok":true,...} ou {"ok":false,"erreur":"..."}.
     * Lance IOException si le serveur est injoignable,
     * Exception avec le message du serveur si la réponse est "ok":false.
     */
    public static JSONObject post(String script, ContentValues params) throws Exception {
        HttpURLConnection cnx = (HttpURLConnection) new URL(BASE_URL + script).openConnection();
        cnx.setConnectTimeout(DELAI_MS);
        cnx.setReadTimeout(DELAI_MS);
        cnx.setRequestMethod("POST");
        cnx.setDoOutput(true);
        cnx.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        try {
            OutputStream out = cnx.getOutputStream();
            out.write(encoder(params).getBytes("UTF-8"));
            out.close();
            JSONObject reponse = new JSONObject(lire(cnx));
            if (!reponse.optBoolean("ok")) {
                throw new Exception(reponse.optString("erreur", "Erreur du serveur"));
            }
            return reponse;
        } finally {
            cnx.disconnect();
        }
    }

    public static String encoder(ContentValues params) throws IOException {
        StringBuilder sb = new StringBuilder();
        for (String cle : params.keySet()) {
            if (sb.length() > 0) sb.append('&');
            sb.append(URLEncoder.encode(cle, "UTF-8"))
              .append('=')
              .append(URLEncoder.encode(params.getAsString(cle), "UTF-8"));
        }
        return sb.toString();
    }

    private static String lire(HttpURLConnection cnx) throws IOException {
        if (cnx.getResponseCode() != HttpURLConnection.HTTP_OK) {
            throw new IOException("HTTP " + cnx.getResponseCode());
        }
        BufferedReader in = new BufferedReader(new InputStreamReader(cnx.getInputStream(), "UTF-8"));
        try {
            StringBuilder sb = new StringBuilder();
            String ligne;
            while ((ligne = in.readLine()) != null) {
                sb.append(ligne);
            }
            return sb.toString();
        } finally {
            in.close();
        }
    }
}
