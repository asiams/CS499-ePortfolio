
package com.example.mod3asiasprings;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private EditText usernameText;
    private EditText passwordText;
    private Button buttonLogin;
    private Button buttonCreateAccount;

    private DatabaseHelper databaseHelper;

    // Shared key used to pass the logged-in user's ID to other activities.
    public static final String EXTRA_USER_ID =
            "com.example.mod3asiasprings.USER_ID";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        usernameText = findViewById(R.id.usernameText);
        passwordText = findViewById(R.id.passwordText);
        buttonLogin = findViewById(R.id.buttonLogin);
        buttonCreateAccount = findViewById(R.id.buttonCreateAccount);

        databaseHelper = new DatabaseHelper(this);

        buttonLogin.setOnClickListener(v -> loginUser());
        buttonCreateAccount.setOnClickListener(v -> createAccount());
    }

    /*
     * Verify the login information and retrieve the user's unique ID.
     * The ID is passed to WeightHistoryActivity so database operations
     * can be limited to the account that successfully logged in.
     */
    private void loginUser() {

        String username = usernameText.getText().toString().trim();
        String password = passwordText.getText().toString().trim();

        if (username.isEmpty() || password.isEmpty()) {

            Toast.makeText(
                    this,
                    "Please enter a username and password.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // Retrieve the account ID instead of only checking credentials.
        int userId = databaseHelper.getUserId(username, password);

        if (userId != -1) {

            Toast.makeText(
                    this,
                    "Login successful.",
                    Toast.LENGTH_SHORT
            ).show();

            Intent intent = new Intent(
                    MainActivity.this,
                    WeightHistoryActivity.class
            );

            // Pass the authenticated user's ID to the next activity.
            intent.putExtra(EXTRA_USER_ID, userId);

            startActivity(intent);

        } else {

            Toast.makeText(
                    this,
                    "Invalid username or password.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Create a new account and save it in the SQLite database.
    private void createAccount() {

        String username = usernameText.getText().toString().trim();
        String password = passwordText.getText().toString().trim();

        if (username.isEmpty() || password.isEmpty()) {

            Toast.makeText(
                    this,
                    "Please enter a username and password.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        boolean accountCreated =
                databaseHelper.addUser(username, password);

        if (accountCreated) {

            Toast.makeText(
                    this,
                    "Account created successfully. You can now log in.",
                    Toast.LENGTH_SHORT
            ).show();

            usernameText.setText("");
            passwordText.setText("");

        } else {

            Toast.makeText(
                    this,
                    "Username already exists.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }
}
