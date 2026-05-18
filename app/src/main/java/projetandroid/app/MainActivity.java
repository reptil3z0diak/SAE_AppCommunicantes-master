package projetandroid.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    public static final String EXTRA_HOST = "projetandroid.app.EXTRA_HOST";
    public static final String EXTRA_PORT = "projetandroid.app.EXTRA_PORT";
    public static final String EXTRA_GROUP = "projetandroid.app.EXTRA_GROUP";

    private static final int REQUEST_LISTE = 1;

    private EditText champHote;
    private EditText champPort;
    private EditText champGroupe;
    private TextView texteResultat;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        champHote = findViewById(R.id.hostInput);
        champPort = findViewById(R.id.portInput);
        champGroupe = findViewById(R.id.groupInput);
        texteResultat = findViewById(R.id.resultTextView);
    }

    public void gotoListView(View view) {
        String hote = champHote.getText().toString().trim();
        String port = champPort.getText().toString().trim();
        String groupe = champGroupe.getText().toString().trim();

        if (hote.isEmpty() || port.isEmpty() || groupe.isEmpty()) {
            texteResultat.setText("Il faut remplir hote, port et groupe");
            return;
        }

        Intent intent = new Intent(this, ListViewActivity.class);
        intent.putExtra(EXTRA_HOST, hote);
        intent.putExtra(EXTRA_PORT, port);
        intent.putExtra(EXTRA_GROUP, groupe);
        startActivityForResult(intent, REQUEST_LISTE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == REQUEST_LISTE && resultCode == RESULT_OK && data != null) {
            String message = data.getStringExtra(ListViewActivity.EXTRA_RESULTAT);
            texteResultat.setText(message);
        }
    }
}
