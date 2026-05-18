package projetandroid.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;

public class ListViewActivity extends AppCompatActivity implements AdapterView.OnItemClickListener, TaskListener {
    public static final String EXTRA_RESULTAT = "projetandroid.app.EXTRA_RESULTAT";

    private ListView listView;
    private TextView texteEtat;
    private ProgressBar progressBar;
    private ArrayAdapter<String> adapter;
    private ArrayList<String> ids;
    private ArrayList<String> etudiants;
    private ArrayList<Boolean> presents;
    private String groupe;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_list_view);

        listView = findViewById(R.id.listViewID);
        texteEtat = findViewById(R.id.statusTextView);
        progressBar = findViewById(R.id.progressBarID);

        ids = new ArrayList<>();
        etudiants = new ArrayList<>();
        presents = new ArrayList<>();

        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_multiple_choice, etudiants);
        listView.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);
        listView.setAdapter(adapter);
        listView.setOnItemClickListener(this);

        Intent intent = getIntent();
        String hote = intent.getStringExtra(MainActivity.EXTRA_HOST);
        String portTexte = intent.getStringExtra(MainActivity.EXTRA_PORT);
        groupe = intent.getStringExtra(MainActivity.EXTRA_GROUP);

        int port;
        try {
            port = Integer.parseInt(portTexte);
        } catch (NumberFormatException exception) {
            texteEtat.setText("Port invalide");
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        NetworkThread thread = new NetworkThread(NetworkThread.ACTION_LOAD, hote, port, groupe, this);
        thread.start();
    }

    @Override
    public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
        boolean isChecked = listView.isItemChecked(position);
        presents.set(position, isChecked);

        String idEtudiant = ids.get(position);
        NetworkThread thread = new NetworkThread(NetworkThread.ACTION_MARK, groupe, idEtudiant, isChecked, this);
        thread.start();

        String nom = etudiants.get(position);
        String status = isChecked ? "present" : "absent";
        System.out.printf("L'etudiant %s est %s\n", nom, status);
    }

    @Override
    public void onTaskComplete(NetworkResult result) {
        UpdateUiTask updateUiTask = new UpdateUiTask(this, result);
        runOnUiThread(updateUiTask);
    }

    public void afficherResultat(NetworkResult result) {
        progressBar.setVisibility(View.GONE);
        texteEtat.setText(result.message);

        if (!result.success) {
            return;
        }

        if (NetworkThread.ACTION_LOAD.equals(result.action)) {
            ids.clear();
            etudiants.clear();
            presents.clear();

            ids.addAll(result.ids);
            etudiants.addAll(result.etudiants);
            presents.addAll(result.presents);

            adapter.notifyDataSetChanged();

            for (int i = 0; i < presents.size(); i++) {
                listView.setItemChecked(i, presents.get(i));
            }
        }
    }

    public void backToMain(View view) {
        int nbPresents = 0;
        for (int i = 0; i < presents.size(); i++) {
            if (presents.get(i)) {
                nbPresents++;
            }
        }

        Intent intent = new Intent();
        intent.putExtra(EXTRA_RESULTAT, "Groupe " + groupe + " : " + nbPresents + " presents");
        setResult(RESULT_OK, intent);
        finish();
    }
}
