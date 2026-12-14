package com.example.mod3asiasprings;

import android.Manifest;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.os.Bundle;
import android.telephony.SmsManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

public class WeightHistoryActivity extends AppCompatActivity {

    private EditText dateInput;
    private EditText weightInput;
    private EditText goalWeightInput;

    private Button buttonAddWeight;
    private Button buttonUpdateWeight;
    private Button buttonSaveGoal;

    private TableLayout weightTable;

    private DatabaseHelper databaseHelper;

    // ID of the weight currently being edited
    private int selectedWeightId = -1;

    private static final int SMS_PERMISSION_CODE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.weight_history);

        dateInput = findViewById(R.id.dateInput);
        weightInput = findViewById(R.id.weightInput);
        goalWeightInput = findViewById(R.id.goalWeightInput);

        buttonAddWeight =
                findViewById(R.id.buttonAddWeight);

        buttonUpdateWeight =
                findViewById(R.id.buttonUpdateWeight);

        buttonSaveGoal =
                findViewById(R.id.buttonSaveGoal);

        weightTable =
                findViewById(R.id.weightTable);

        databaseHelper =
                new DatabaseHelper(this);

        loadWeights();
        loadGoalWeight();

        buttonAddWeight.setOnClickListener(
                v -> addWeight()
        );

        buttonUpdateWeight.setOnClickListener(
                v -> updateWeight()
        );

        buttonSaveGoal.setOnClickListener(
                v -> saveGoalWeight()
        );

        requestSmsPermission();
    }

    // Ask the user for SMS permission
    private void requestSmsPermission() {

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.SEND_SMS
                    },
                    SMS_PERMISSION_CODE
            );
        }
    }

    // Save a goal weight
    private void saveGoalWeight() {

        String goalText =
                goalWeightInput.getText()
                        .toString()
                        .trim();

        if (goalText.isEmpty()) {

            Toast.makeText(
                    this,
                    "Please enter a goal weight.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        double goalWeight;

        try {

            goalWeight =
                    Double.parseDouble(goalText);

        } catch (NumberFormatException e) {

            Toast.makeText(
                    this,
                    "Please enter a valid goal weight.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        boolean saved =
                databaseHelper.saveGoalWeight(
                        goalWeight
                );

        if (saved) {

            Toast.makeText(
                    this,
                    "Goal weight saved.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Display saved goal weight
    private void loadGoalWeight() {

        double savedGoal =
                databaseHelper.getGoalWeight();

        if (savedGoal > 0) {

            goalWeightInput.setText(
                    String.valueOf(savedGoal)
            );
        }
    }

    // Create a new weight entry
    private void addWeight() {

        String date =
                dateInput.getText()
                        .toString()
                        .trim();

        String weightText =
                weightInput.getText()
                        .toString()
                        .trim();

        if (date.isEmpty() ||
                weightText.isEmpty()) {

            Toast.makeText(
                    this,
                    "Please enter a date and weight.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        double weight;

        try {

            weight =
                    Double.parseDouble(weightText);

        } catch (NumberFormatException e) {

            Toast.makeText(
                    this,
                    "Please enter a valid weight.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        boolean added =
                databaseHelper.addWeight(
                        date,
                        weight
                );

        if (added) {

            Toast.makeText(
                    this,
                    "Weight added.",
                    Toast.LENGTH_SHORT
            ).show();

            checkGoalWeight(weight);

            clearWeightInputs();

            loadWeights();

        } else {

            Toast.makeText(
                    this,
                    "Unable to add weight.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Update the selected weight
    private void updateWeight() {

        if (selectedWeightId == -1) {

            Toast.makeText(
                    this,
                    "Select a weight to edit first.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String date =
                dateInput.getText()
                        .toString()
                        .trim();

        String weightText =
                weightInput.getText()
                        .toString()
                        .trim();

        if (date.isEmpty() ||
                weightText.isEmpty()) {

            Toast.makeText(
                    this,
                    "Please enter a date and weight.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        double weight;

        try {

            weight =
                    Double.parseDouble(weightText);

        } catch (NumberFormatException e) {

            Toast.makeText(
                    this,
                    "Please enter a valid weight.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        boolean updated =
                databaseHelper.updateWeight(
                        selectedWeightId,
                        date,
                        weight
                );

        if (updated) {

            Toast.makeText(
                    this,
                    "Weight updated.",
                    Toast.LENGTH_SHORT
            ).show();

            checkGoalWeight(weight);

            selectedWeightId = -1;

            buttonUpdateWeight.setEnabled(false);
            buttonAddWeight.setEnabled(true);

            clearWeightInputs();

            loadWeights();
        }
    }

    // Check whether the goal has been reached
    private void checkGoalWeight(
            double currentWeight) {

        double goalWeight =
                databaseHelper.getGoalWeight();

        if (goalWeight > 0 &&
                currentWeight <= goalWeight) {

            sendGoalSms();
        }
    }

    // Send SMS when goal weight is reached
    private void sendGoalSms() {

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.SEND_SMS)
                == PackageManager.PERMISSION_GRANTED) {

            try {

                SmsManager smsManager =
                        SmsManager.getDefault();

                // Test number for emulator/class project
                String phoneNumber =
                        "1234567890";

                String message =
                        "Congratulations! You reached your goal weight!";

                smsManager.sendTextMessage(
                        phoneNumber,
                        null,
                        message,
                        null,
                        null
                );

                Toast.makeText(
                        this,
                        "Goal reached! SMS alert sent.",
                        Toast.LENGTH_SHORT
                ).show();

            } catch (Exception e) {

                Toast.makeText(
                        this,
                        "Goal reached, but SMS could not be sent.",
                        Toast.LENGTH_SHORT
                ).show();
            }

        } else {

            // App still works when SMS permission is denied
            Toast.makeText(
                    this,
                    "Goal reached! SMS permission was not granted.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Display all weights from SQLite
    private void loadWeights() {

        // Keep only the heading row
        while (weightTable.getChildCount() > 1) {
            weightTable.removeViewAt(1);
        }

        Cursor cursor =
                databaseHelper.getAllWeights();

        if (cursor.moveToFirst()) {

            do {

                int id = cursor.getInt(
                        cursor.getColumnIndexOrThrow(
                                "id"
                        )
                );

                String date = cursor.getString(
                        cursor.getColumnIndexOrThrow(
                                "date"
                        )
                );

                double weight = cursor.getDouble(
                        cursor.getColumnIndexOrThrow(
                                "weight"
                        )
                );

                TableRow row =
                        new TableRow(this);

                TextView dateView =
                        new TextView(this);

                dateView.setText(date);
                dateView.setPadding(
                        10,
                        10,
                        10,
                        10
                );

                TextView weightView =
                        new TextView(this);

                weightView.setText(
                        weight + " lbs"
                );

                weightView.setPadding(
                        10,
                        10,
                        10,
                        10
                );

                Button editButton =
                        new Button(this);

                editButton.setText("Edit");

                Button deleteButton =
                        new Button(this);

                deleteButton.setText("Delete");

                // Load record into input fields for editing
                editButton.setOnClickListener(v -> {

                    selectedWeightId = id;

                    dateInput.setText(date);

                    weightInput.setText(
                            String.valueOf(weight)
                    );

                    buttonUpdateWeight.setEnabled(true);
                    buttonAddWeight.setEnabled(false);

                    Toast.makeText(
                            this,
                            "Change the values and press Update Weight.",
                            Toast.LENGTH_SHORT
                    ).show();
                });

                // Delete the selected database record
                deleteButton.setOnClickListener(v -> {

                    boolean deleted =
                            databaseHelper.deleteWeight(id);

                    if (deleted) {

                        Toast.makeText(
                                this,
                                "Weight deleted.",
                                Toast.LENGTH_SHORT
                        ).show();

                        if (selectedWeightId == id) {

                            selectedWeightId = -1;

                            clearWeightInputs();

                            buttonUpdateWeight.setEnabled(false);
                            buttonAddWeight.setEnabled(true);
                        }

                        loadWeights();
                    }
                });

                row.addView(dateView);
                row.addView(weightView);
                row.addView(editButton);
                row.addView(deleteButton);

                weightTable.addView(row);

            } while (cursor.moveToNext());
        }

        cursor.close();
    }

    private void clearWeightInputs() {

        dateInput.setText("");
        weightInput.setText("");
    }
}
