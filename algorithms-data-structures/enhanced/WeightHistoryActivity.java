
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

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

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

    // Existing Weight Progress Dashboard fields
    private TextView startingWeightText;
    private TextView currentWeightText;
    private TextView weightChangeText;
    private TextView dashboardGoalWeightText;
    private TextView goalProgressText;

    // TextViews for the new weight trend analysis feature
    private TextView averageWeightText;
    private TextView recentComparisonText;
    private TextView weightTrendText;

    private DatabaseHelper databaseHelper;

    // Identifies the account whose weight records and goal are being managed.
    private int currentUserId = -1;

    // Stores the ID of the weight record currently being edited.
    private int selectedWeightId = -1;

    private static final int SMS_PERMISSION_CODE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.weight_history);

        dateInput = findViewById(R.id.dateInput);
        weightInput = findViewById(R.id.weightInput);
        goalWeightInput = findViewById(R.id.goalWeightInput);

        buttonAddWeight = findViewById(R.id.buttonAddWeight);
        buttonUpdateWeight = findViewById(R.id.buttonUpdateWeight);
        buttonSaveGoal = findViewById(R.id.buttonSaveGoal);

        weightTable = findViewById(R.id.weightTable);

        // Connect the existing dashboard TextViews.
        startingWeightText = findViewById(R.id.startingWeightText);
        currentWeightText = findViewById(R.id.currentWeightText);
        weightChangeText = findViewById(R.id.weightChangeText);
        dashboardGoalWeightText = findViewById(R.id.dashboardGoalWeightText);
        goalProgressText = findViewById(R.id.goalProgressText);

        // Connect the new trend analysis TextViews.
        averageWeightText = findViewById(R.id.averageWeightText);
        recentComparisonText = findViewById(R.id.recentComparisonText);
        weightTrendText = findViewById(R.id.weightTrendText);

        databaseHelper = new DatabaseHelper(this);

        // Get the signed-in user's ID so database operations stay account-specific.
        currentUserId = getIntent().getIntExtra(MainActivity.EXTRA_USER_ID, -1);

        if (currentUserId == -1) {
            Toast.makeText(this, "Please log in again.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadWeights();
        loadGoalWeight();

        buttonAddWeight.setOnClickListener(v -> addWeight());
        buttonUpdateWeight.setOnClickListener(v -> updateWeight());
        buttonSaveGoal.setOnClickListener(v -> saveGoalWeight());

        requestSmsPermission();
    }

    // Request permission before sending an SMS notification.
    private void requestSmsPermission() {

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.SEND_SMS)
                != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.SEND_SMS},
                    SMS_PERMISSION_CODE
            );
        }
    }

    // Save the user's goal weight.
    private void saveGoalWeight() {

        String goalText = goalWeightInput.getText()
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
            goalWeight = Double.parseDouble(goalText);

            if (goalWeight <= 0) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException e) {
            Toast.makeText(
                    this,
                    "Please enter a valid goal weight.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        // Save the goal using the current user's ID.
        boolean saved = databaseHelper.saveGoalWeight(currentUserId, goalWeight);

        if (saved) {
            Toast.makeText(
                    this,
                    "Goal weight saved.",
                    Toast.LENGTH_SHORT
            ).show();

            updateProgressDashboard();

        } else {
            Toast.makeText(
                    this,
                    "Unable to save goal weight.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Load the saved goal weight from the current user's account.
    private void loadGoalWeight() {

        double savedGoal = databaseHelper.getGoalWeight(currentUserId);

        if (savedGoal > 0) {
            goalWeightInput.setText(String.valueOf(savedGoal));
        }

        updateProgressDashboard();
    }

    // Add a new weight entry to the current user's database records.
    private void addWeight() {

        String date = dateInput.getText()
                .toString()
                .trim();

        String weightText = weightInput.getText()
                .toString()
                .trim();

        if (date.isEmpty() || weightText.isEmpty()) {
            Toast.makeText(
                    this,
                    "Please enter a date and weight.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        double weight;

        try {
            weight = Double.parseDouble(weightText);

            if (weight <= 0) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException e) {
            Toast.makeText(
                    this,
                    "Please enter a valid weight.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        // Associate the new weight entry with the logged-in user.
        boolean added = databaseHelper.addWeight(currentUserId, date, weight);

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

    // Update an existing weight entry belonging to the current user.
    private void updateWeight() {

        if (selectedWeightId == -1) {
            Toast.makeText(
                    this,
                    "Select a weight to edit first.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        String date = dateInput.getText()
                .toString()
                .trim();

        String weightText = weightInput.getText()
                .toString()
                .trim();

        if (date.isEmpty() || weightText.isEmpty()) {
            Toast.makeText(
                    this,
                    "Please enter a date and weight.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        double weight;

        try {
            weight = Double.parseDouble(weightText);

            if (weight <= 0) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException e) {
            Toast.makeText(
                    this,
                    "Please enter a valid weight.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        // The user ID ensures the update cannot affect another account's record.
        boolean updated = databaseHelper.updateWeight(
                selectedWeightId,
                currentUserId,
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

        } else {
            Toast.makeText(
                    this,
                    "Unable to update weight.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // Check whether the user has reached their goal weight.
    private void checkGoalWeight(double currentWeight) {

        double goalWeight = databaseHelper.getGoalWeight(currentUserId);

        if (goalWeight > 0 && currentWeight <= goalWeight) {
            sendGoalSms();
        }
    }

    // Send an SMS notification when the goal is reached.
    private void sendGoalSms() {

        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.SEND_SMS)
                == PackageManager.PERMISSION_GRANTED) {

            try {
                SmsManager smsManager = SmsManager.getDefault();

                // Test number used for the class project.
                String phoneNumber = "1234567890";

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
            Toast.makeText(
                    this,
                    "Goal reached! SMS permission was not granted.",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    /*
     * This class represents one weight record retrieved from SQLite.
     * Keeping the ID, date, weight, and parsed date together makes
     * each record easier to sort, compare, and display.
     */
    private static class WeightEntry {

        final int id;
        final String date;
        final double weight;
        final Date parsedDate;

        WeightEntry(int id, String date, double weight, Date parsedDate) {
            this.id = id;
            this.date = date;
            this.weight = weight;
            this.parsedDate = parsedDate;
        }
    }

    /*
     * Convert a saved date into a Date object.
     * This allows the application to compare dates chronologically
     * instead of relying on the order in which records were entered.
     */
    private Date parseWeightDate(String value) {

        String[] formats = {
                "MM/dd/yy",
                "MM/dd/yyyy",
                "yyyy-MM-dd"
        };

        for (String format : formats) {

            SimpleDateFormat dateFormat =
                    new SimpleDateFormat(format, Locale.US);

            dateFormat.setLenient(false);

            try {
                return dateFormat.parse(value);

            } catch (ParseException ignored) {
                // Try the next supported date format.
            }
        }

        return null;
    }

    /*
     * Retrieve saved weight records for the logged-in user and place
     * them into an ArrayList for sorting and trend analysis.
     */
    private List<WeightEntry> getSortedWeightEntries() {

        List<WeightEntry> entries = new ArrayList<>();

        // Only retrieve records associated with the current user.
        Cursor cursor = databaseHelper.getAllWeights(currentUserId);

        if (cursor == null) {
            return entries;
        }

        try {

            int idColumn =
                    cursor.getColumnIndexOrThrow("id");

            int dateColumn =
                    cursor.getColumnIndexOrThrow("date");

            int weightColumn =
                    cursor.getColumnIndexOrThrow("weight");

            while (cursor.moveToNext()) {

                int id = cursor.getInt(idColumn);
                String date = cursor.getString(dateColumn);
                double weight = cursor.getDouble(weightColumn);

                // Store each database record as a WeightEntry object.
                entries.add(
                        new WeightEntry(
                                id,
                                date,
                                weight,
                                parseWeightDate(date)
                        )
                );
            }

        } finally {
            cursor.close();
        }

        /*
         * Sort entries from oldest to newest.
         * This ensures that average and trend calculations use
         * the correct chronological order.
         */
        Collections.sort(entries, new Comparator<WeightEntry>() {

            @Override
            public int compare(
                    WeightEntry first,
                    WeightEntry second) {

                // Put dates that cannot be parsed at the end.
                if (first.parsedDate == null
                        && second.parsedDate == null) {
                    return first.date.compareTo(second.date);
                }

                if (first.parsedDate == null) {
                    return 1;
                }

                if (second.parsedDate == null) {
                    return -1;
                }

                return first.parsedDate.compareTo(second.parsedDate);
            }
        });

        return entries;
    }

    /*
     * Load the weight history using the sorted ArrayList.
     * The newest records appear first in the table.
     * The dashboard and trend analysis are refreshed afterward.
     */
    private void loadWeights() {

        // Remove previous rows but keep the table heading.
        while (weightTable.getChildCount() > 1) {
            weightTable.removeViewAt(1);
        }

        List<WeightEntry> entries = getSortedWeightEntries();

        // Display newest entries first.
        for (int index = entries.size() - 1; index >= 0; index--) {

            WeightEntry entry = entries.get(index);

            int id = entry.id;
            String date = entry.date;
            double weight = entry.weight;

            TableRow row = new TableRow(this);

            TextView dateView = new TextView(this);
            dateView.setText(date);
            dateView.setPadding(10, 10, 10, 10);

            TextView weightView = new TextView(this);
            weightView.setText(
                    String.format(Locale.US, "%.1f lbs", weight)
            );
            weightView.setPadding(10, 10, 10, 10);

            Button editButton = new Button(this);
            editButton.setText("Edit");

            Button deleteButton = new Button(this);
            deleteButton.setText("Delete");

            // Load the selected record into the input fields for editing.
            editButton.setOnClickListener(v -> {

                selectedWeightId = id;

                dateInput.setText(date);
                weightInput.setText(String.valueOf(weight));

                buttonUpdateWeight.setEnabled(true);
                buttonAddWeight.setEnabled(false);

                Toast.makeText(
                        this,
                        "Change the values and press Update Weight.",
                        Toast.LENGTH_SHORT
                ).show();
            });

            // Delete the selected record only if it belongs to this user.
            deleteButton.setOnClickListener(v -> {

                boolean deleted = databaseHelper.deleteWeight(id, currentUserId);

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

                } else {

                    Toast.makeText(
                            this,
                            "Unable to delete weight.",
                            Toast.LENGTH_SHORT
                    ).show();
                }
            });

            row.addView(dateView);
            row.addView(weightView);
            row.addView(editButton);
            row.addView(deleteButton);

            weightTable.addView(row);
        }

        // Refresh both the original dashboard and the new analysis.
        updateProgressDashboard();
        updateWeightTrendAnalysis(entries);
    }

    /*
     * Calculate the average weight and compare the two most recent
     * entries to identify the user's latest weight trend.
     */
    private void updateWeightTrendAnalysis(
            List<WeightEntry> entries) {

        // Display default messages when no records are available.
        if (entries.isEmpty()) {

            averageWeightText.setText("Average Weight: --");

            recentComparisonText.setText(
                    "Recent Comparison: Add at least two entries"
            );

            weightTrendText.setText(
                    "Weight Trend: No data available"
            );

            return;
        }

        /*
         * Average calculation:
         * Add all saved weights and divide by the number of entries.
         */
        double totalWeight = 0;

        for (WeightEntry entry : entries) {
            totalWeight += entry.weight;
        }

        double averageWeight = totalWeight / entries.size();

        averageWeightText.setText(
                String.format(
                        Locale.US,
                        "Average Weight: %.1f lbs (%d entries)",
                        averageWeight,
                        entries.size()
                )
        );

        // At least two entries are needed for a comparison.
        if (entries.size() < 2) {

            recentComparisonText.setText(
                    "Recent Comparison: Add another entry to compare"
            );

            weightTrendText.setText(
                    "Weight Trend: Not enough data"
            );

            return;
        }

        /*
         * Since the list is sorted oldest to newest,
         * the last two elements represent the most recent entries.
         */
        WeightEntry previous =
                entries.get(entries.size() - 2);

        WeightEntry latest =
                entries.get(entries.size() - 1);

        // Calculate the difference between the two entries.
        double difference = latest.weight - previous.weight;

        recentComparisonText.setText(
                String.format(
                        Locale.US,
                        "Recent Comparison: %+.1f lbs since %s",
                        difference,
                        previous.date
                )
        );

        /*
         * Changes greater than 0.1 lb are considered increasing.
         * Changes below -0.1 lb are considered decreasing.
         * Smaller changes are considered stable.
         */
        if (difference > 0.1) {

            weightTrendText.setText(
                    "Weight Trend: Increasing"
            );

        } else if (difference < -0.1) {

            weightTrendText.setText(
                    "Weight Trend: Decreasing"
            );

        } else {

            weightTrendText.setText(
                    "Weight Trend: Stable"
            );
        }
    }

    // Calculate and display the existing weight progress dashboard.
    private void updateProgressDashboard() {

        // Retrieve only the current user's weight records.
        Cursor cursor = databaseHelper.getAllWeights(currentUserId);

        if (cursor == null) {
            return;
        }

        try {

            if (!cursor.moveToFirst()) {

                startingWeightText.setText("Starting Weight: --");
                currentWeightText.setText("Current Weight: --");
                weightChangeText.setText("Weight Change: --");
                dashboardGoalWeightText.setText("Goal Weight: --");
                goalProgressText.setText(
                        "Goal Progress: No weight entries yet"
                );

                return;
            }

            // The database returns the newest entry first.
            double currentWeight = cursor.getDouble(
                    cursor.getColumnIndexOrThrow("weight")
            );

            // The last record represents the oldest entry.
            cursor.moveToLast();

            double startingWeight = cursor.getDouble(
                    cursor.getColumnIndexOrThrow("weight")
            );

            // Retrieve the goal weight belonging to the current user.
            double goalWeight = databaseHelper.getGoalWeight(currentUserId);

            startingWeightText.setText(
                    String.format(
                            Locale.US,
                            "Starting Weight: %.1f lbs",
                            startingWeight
                    )
            );

            currentWeightText.setText(
                    String.format(
                            Locale.US,
                            "Current Weight: %.1f lbs",
                            currentWeight
                    )
            );

            // Calculate the total change from the starting weight.
            double weightChange = currentWeight - startingWeight;

            if (weightChange < 0) {

                weightChangeText.setText(
                        String.format(
                                Locale.US,
                                "Weight Change: Lost %.1f lbs",
                                Math.abs(weightChange)
                        )
                );

            } else if (weightChange > 0) {

                weightChangeText.setText(
                        String.format(
                                Locale.US,
                                "Weight Change: Gained %.1f lbs",
                                weightChange
                        )
                );

            } else {

                weightChangeText.setText(
                        "Weight Change: No change"
                );
            }

            // Display the goal and calculate progress toward it.
            if (goalWeight > 0) {

                dashboardGoalWeightText.setText(
                        String.format(
                                Locale.US,
                                "Goal Weight: %.1f lbs",
                                goalWeight
                        )
                );

                // Determine whether the goal has been reached.
                boolean goalReached;

                if (startingWeight > goalWeight) {
                    goalReached = currentWeight <= goalWeight;

                } else if (startingWeight < goalWeight) {
                    goalReached = currentWeight >= goalWeight;

                } else {
                    goalReached = true;
                }

                if (goalReached) {

                    goalProgressText.setText(
                            "Goal Progress: Goal reached!"
                    );

                } else {

                    double progress =
                            ((currentWeight - startingWeight) /
                                    (goalWeight - startingWeight)) * 100;

                    // Keep the progress value between 0 and 100 percent.
                    progress = Math.max(0, Math.min(100, progress));

                    goalProgressText.setText(
                            String.format(
                                    Locale.US,
                                    "Goal Progress: %.1f%%",
                                    progress
                            )
                    );
                }

            } else {

                dashboardGoalWeightText.setText(
                        "Goal Weight: Not set"
                );

                goalProgressText.setText(
                        "Goal Progress: Set a goal to track progress"
                );
            }

        } catch (Exception e) {

            Toast.makeText(
                    this,
                    "Unable to update weight progress.",
                    Toast.LENGTH_SHORT
            ).show();

        } finally {
            cursor.close();
        }
    }

    // Clear the date and weight input fields after saving or updating.
    private void clearWeightInputs() {

        dateInput.setText("");
        weightInput.setText("");
    }
}