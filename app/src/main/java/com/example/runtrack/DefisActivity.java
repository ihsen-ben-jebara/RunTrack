package com.example.runtrack;

import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

/** Gestion des défis : réservée au coach (rôle admin). */
public class DefisActivity extends AppCompatActivity {

    private SQLiteDatabase bdd;
    private EditText etNom, etDistance, etDuree;
    private SimpleCursorAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        bdd = DatabaseHelper.getBdd(this);
        Utilisateur u = TableUtilisateurs.get(bdd, Session.getEmail(this));
        if (u == null || !u.estAdmin()) {
            Toast.makeText(this, R.string.reserve_coach, Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        setContentView(R.layout.activity_defis);
        etNom = (EditText) findViewById(R.id.etNomDefi);
        etDistance = (EditText) findViewById(R.id.etDistance);
        etDuree = (EditText) findViewById(R.id.etDuree);
        ListView lvDefis = (ListView) findViewById(R.id.lvDefis);

        adapter = new SimpleCursorAdapter(this,
                android.R.layout.simple_list_item_2,
                TableDefis.getAll(bdd),
                new String[]{"nom", "details"},
                new int[]{android.R.id.text1, android.R.id.text2}, 0);
        lvDefis.setAdapter(adapter);

        findViewById(R.id.btnAjouter).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ajouter();
            }
        });
    }

    private void ajouter() {
        String nom = etNom.getText().toString().trim();
        if (nom.isEmpty()) {
            etNom.setError(getString(R.string.erreur_champ_vide));
            return;
        }
        if (TableDefis.existe(bdd, nom)) {
            etNom.setError(getString(R.string.erreur_defi_existe));
            return;
        }
        double km = lireNombre(etDistance);
        if (km < 0.1 || km > 100) {
            etDistance.setError(getString(R.string.erreur_distance));
            return;
        }
        double minutes = lireNombre(etDuree);
        if (minutes < 1 || minutes > 600) {
            etDuree.setError(getString(R.string.erreur_duree));
            return;
        }

        TableDefis.insert(bdd, nom, (int) Math.round(km * 1000), (int) minutes);
        etNom.setText("");
        etDistance.setText("");
        etDuree.setText("");
        adapter.changeCursor(TableDefis.getAll(bdd));
        Toast.makeText(this, R.string.defi_ajoute, Toast.LENGTH_SHORT).show();
    }

    /** Nombre saisi (virgule acceptée), ou -1 s'il est invalide. */
    private static double lireNombre(EditText champ) {
        try {
            return Double.parseDouble(champ.getText().toString().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    @Override
    protected void onDestroy() {
        if (adapter != null) adapter.changeCursor(null);
        super.onDestroy();
    }
}
