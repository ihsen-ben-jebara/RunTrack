package com.example.runtrack;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;

/**
 * Historique des courses, trié et filtré (défi, résultat). Le coach voit celles de tous.
 * Toucher une course affiche son point de départ GPS sur une carte (intent geo:).
 */
public class HistoriqueActivity extends AppCompatActivity {

    private SQLiteDatabase bdd;
    private Utilisateur utilisateur;
    private Spinner spTri, spDefi, spResultat;
    private TextView tvResume;
    private SimpleCursorAdapter adapter;
    private final ArrayList<String> uuidsDefis = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_historique);
        bdd = DatabaseHelper.getBdd(this);
        utilisateur = TableUtilisateurs.get(bdd, Session.getEmail(this));
        if (utilisateur.estAdmin()) {
            setTitle(R.string.titre_toutes_courses);
        }

        spTri = (Spinner) findViewById(R.id.spTri);
        spDefi = (Spinner) findViewById(R.id.spDefi);
        spResultat = (Spinner) findViewById(R.id.spResultat);
        tvResume = (TextView) findViewById(R.id.tvResume);
        ListView lvCourses = (ListView) findViewById(R.id.lvCourses);

        spTri.setAdapter(adapterDepuis(R.array.tris));
        spResultat.setAdapter(adapterDepuis(R.array.resultats));

        // Filtre défi : "Tous les défis" (uuid null) puis chaque défi
        ArrayList<String> noms = new ArrayList<>();
        noms.add(getString(R.string.tous_defis));
        uuidsDefis.add(null);
        Cursor cursor = TableDefis.getAll(bdd);
        try {
            while (cursor.moveToNext()) {
                uuidsDefis.add(cursor.getString(1));
                noms.add(cursor.getString(2));
            }
        } finally {
            cursor.close();
        }
        ArrayAdapter<String> adapterDefis = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, noms);
        adapterDefis.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spDefi.setAdapter(adapterDefis);

        adapter = new SimpleCursorAdapter(this,
                android.R.layout.simple_list_item_2,
                null,
                new String[]{"defi", "details"},
                new int[]{android.R.id.text1, android.R.id.text2}, 0);
        lvCourses.setAdapter(adapter);
        lvCourses.setEmptyView(findViewById(R.id.tvVide));
        lvCourses.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                afficherDepart(id);
            }
        });

        AdapterView.OnItemSelectedListener ecouteur = new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                recharger();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        };
        spTri.setOnItemSelectedListener(ecouteur);
        spDefi.setOnItemSelectedListener(ecouteur);
        spResultat.setOnItemSelectedListener(ecouteur);
    }

    private ArrayAdapter<CharSequence> adapterDepuis(int tableau) {
        ArrayAdapter<CharSequence> a = ArrayAdapter.createFromResource(this, tableau,
                android.R.layout.simple_spinner_item);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        return a;
    }

    private void recharger() {
        String email = utilisateur.estAdmin() ? null : utilisateur.email;
        Cursor cursor = TableCourses.getListe(bdd, email,
                uuidsDefis.get(spDefi.getSelectedItemPosition()),
                spResultat.getSelectedItemPosition(),
                spTri.getSelectedItemPosition());

        int totalM = 0;
        int colDistance = cursor.getColumnIndexOrThrow("distance_m");
        while (cursor.moveToNext()) {
            totalM += cursor.getInt(colDistance);
        }
        tvResume.setText(getString(R.string.resume_courses, cursor.getCount(), totalM / 1000.0));

        adapter.changeCursor(cursor);   // ferme l'ancien curseur
    }

    /** Affichage d'emplacement : ouvre l'application de cartes sur le point de départ. */
    private void afficherDepart(long idCourse) {
        double[] depart = TableCourses.getDepart(bdd, idCourse);
        if (depart == null) {
            Toast.makeText(this, R.string.pas_de_position, Toast.LENGTH_SHORT).show();
            return;
        }
        String coord = depart[0] + "," + depart[1];
        Uri geo = Uri.parse("geo:" + coord + "?q=" + coord + "(" + Uri.encode(getString(R.string.depart)) + ")");
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, geo));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.pas_d_app_carte, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    protected void onDestroy() {
        adapter.changeCursor(null);
        super.onDestroy();
    }
}
