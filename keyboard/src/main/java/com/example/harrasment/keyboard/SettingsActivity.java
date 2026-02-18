package com.example.harrasment.keyboard;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class SettingsActivity extends AppCompatActivity {

    private EditText etKeywords;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        etKeywords = findViewById(R.id.et_keywords);
        Button btnSave = findViewById(R.id.btn_save);

        prefs = getSharedPreferences("SafeKeyboardPrefs", MODE_PRIVATE);
        String currentKeywords = prefs.getString("keywords", "hate, stupid, ugly, idiot, moron");
        etKeywords.setText(currentKeywords);

        btnSave.setOnClickListener(v -> {
            String newKeywords = etKeywords.getText().toString();
            prefs.edit().putString("keywords", newKeywords).apply();
            Toast.makeText(this, "Settings Saved", Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}
