package com.example.shelfwise;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

public final class RegisterActivity extends Activity {
    private static final String SESSION = "shelfwise_session";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_register);
        EditText username = findViewById(R.id.username);
        EditText password = findViewById(R.id.password);
        EditText confirm = findViewById(R.id.confirm_password);
        Button register = findViewById(R.id.register_button);
        register.setOnClickListener(view -> {
            String name = username.getText().toString().trim();
            String secret = password.getText().toString();
            if (name.length() < 3) {
                username.setError("Use at least 3 characters.");
                return;
            }
            if (secret.length() < 6) {
                password.setError("Use at least 6 characters.");
                return;
            }
            if (!secret.equals(confirm.getText().toString())) {
                confirm.setError("Passwords do not match.");
                return;
            }
            LibraryDb database = new LibraryDb(this);
            long userId = database.createAccount(name, secret);
            if (userId < 0) {
                username.setError("That username is already in use.");
                return;
            }
            database.seedBooks(userId);
            getSharedPreferences(SESSION, MODE_PRIVATE).edit().putLong("user_id", userId)
                    .putString("username", name).apply();
            Toast.makeText(this, "Your library is ready.", Toast.LENGTH_SHORT).show();
            Intent intent = new Intent(this, MainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });
    }
}
