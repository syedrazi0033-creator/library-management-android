package com.example.shelfwise;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

public final class LoginActivity extends Activity {
    private static final String SESSION = "shelfwise_session";

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (getSharedPreferences(SESSION, MODE_PRIVATE).contains("user_id")) {
            openLibrary();
            return;
        }
        setContentView(R.layout.activity_login);
        EditText username = findViewById(R.id.username);
        EditText password = findViewById(R.id.password);
        Button login = findViewById(R.id.login_button);
        TextView signup = findViewById(R.id.signup_link);
        login.setOnClickListener(view -> {
            String name = username.getText().toString().trim();
            String secret = password.getText().toString();
            if (name.isEmpty() || secret.isEmpty()) {
                Toast.makeText(this, "Enter your username and password.", Toast.LENGTH_SHORT).show();
                return;
            }
            long userId = new LibraryDb(this).authenticate(name, secret);
            if (userId < 0) {
                Toast.makeText(this, "That username and password do not match.", Toast.LENGTH_SHORT).show();
                return;
            }
            getSharedPreferences(SESSION, MODE_PRIVATE).edit().putLong("user_id", userId)
                    .putString("username", name).apply();
            openLibrary();
        });
        signup.setOnClickListener(view -> startActivity(new Intent(this, RegisterActivity.class)));
    }

    private void openLibrary() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
