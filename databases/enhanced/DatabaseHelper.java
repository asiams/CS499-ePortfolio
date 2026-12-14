
package com.example.mod3asiasprings;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "WeightTracker.db";
    private static final int DATABASE_VERSION = 2;

    // Users table
    private static final String TABLE_USERS = "users";
    private static final String USER_ID = "id";
    private static final String USERNAME = "username";
    private static final String PASSWORD = "password";

    // Weights table
    private static final String TABLE_WEIGHTS = "weights";
    private static final String WEIGHT_ID = "id";
    private static final String WEIGHT_DATE = "date";
    private static final String WEIGHT_VALUE = "weight";

    // Goals table
    private static final String TABLE_GOALS = "goals";
    private static final String GOAL_ID = "id";
    private static final String GOAL_WEIGHT = "goal_weight";

    // Connects weight and goal records to their individual user accounts.
    private static final String USER_FOREIGN_KEY = "user_id";

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    /*
     * Enable foreign key enforcement whenever the database is opened.
     * This helps prevent records from referencing nonexistent users.
     */
    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        // Stores usernames and passwords for registered accounts.
        db.execSQL(
                "CREATE TABLE " + TABLE_USERS + " (" +
                        USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        USERNAME + " TEXT UNIQUE, " +
                        PASSWORD + " TEXT)"
        );

        /*
         * Each weight record belongs to one user.
         * The foreign key connects the record to the users table.
         */
        db.execSQL(
                "CREATE TABLE " + TABLE_WEIGHTS + " (" +
                        WEIGHT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        WEIGHT_DATE + " TEXT, " +
                        WEIGHT_VALUE + " REAL, " +
                        USER_FOREIGN_KEY + " INTEGER NOT NULL, " +
                        "FOREIGN KEY (" + USER_FOREIGN_KEY + ") " +
                        "REFERENCES " + TABLE_USERS + "(" + USER_ID + ") " +
                        "ON DELETE CASCADE)"
        );

        /*
         * Each user has a separate goal weight.
         * A user ID prevents goal information from being shared
         * between different accounts.
         */
        db.execSQL(
                "CREATE TABLE " + TABLE_GOALS + " (" +
                        GOAL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        GOAL_WEIGHT + " REAL, " +
                        USER_FOREIGN_KEY + " INTEGER NOT NULL UNIQUE, " +
                        "FOREIGN KEY (" + USER_FOREIGN_KEY + ") " +
                        "REFERENCES " + TABLE_USERS + "(" + USER_ID + ") " +
                        "ON DELETE CASCADE)"
        );

        // Indexes help the application find records by user ID faster.
        createUserIndexes(db);
    }

    /*
     * Create indexes for the user ID columns.
     * These indexes improve searches when loading account-specific data.
     */
    private void createUserIndexes(SQLiteDatabase db) {

        db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_weights_user " +
                        "ON " + TABLE_WEIGHTS + "(" + USER_FOREIGN_KEY + ")"
        );

        db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_goals_user " +
                        "ON " + TABLE_GOALS + "(" + USER_FOREIGN_KEY + ")"
        );
    }

    /*
     * Upgrade the existing database without deleting saved records.
     *
     * Older weight and goal records receive a NULL user ID because
     * their original account ownership cannot be determined safely.
     * New records must have a valid user ID.
     */
    @Override
    public void onUpgrade(
            SQLiteDatabase db,
            int oldVersion,
            int newVersion) {

        if (oldVersion < 2) {

            // Add the account relationship to existing weight records.
            db.execSQL(
                    "ALTER TABLE " + TABLE_WEIGHTS +
                            " ADD COLUMN " + USER_FOREIGN_KEY +
                            " INTEGER REFERENCES " + TABLE_USERS +
                            "(" + USER_ID + ") ON DELETE CASCADE"
            );

            // Add the account relationship to existing goal records.
            db.execSQL(
                    "ALTER TABLE " + TABLE_GOALS +
                            " ADD COLUMN " + USER_FOREIGN_KEY +
                            " INTEGER REFERENCES " + TABLE_USERS +
                            "(" + USER_ID + ") ON DELETE CASCADE"
            );

            createUserIndexes(db);
        }
    }

    // Add a new user account.
    public boolean addUser(
            String username,
            String password) {

        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(USERNAME, username);
        values.put(PASSWORD, password);

        long result = db.insert(TABLE_USERS, null, values);

        return result != -1;
    }

    /*
     * Check the login information and return the user's unique ID.
     * Returning the ID allows the application to associate future
     * weight entries and goals with the correct account.
     */
    public int getUserId(
            String username,
            String password) {

        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_USERS,
                new String[]{USER_ID},
                USERNAME + "=? AND " + PASSWORD + "=?",
                new String[]{username, password},
                null,
                null,
                null
        );

        int userId = -1;

        try {
            if (cursor.moveToFirst()) {
                userId = cursor.getInt(
                        cursor.getColumnIndexOrThrow(USER_ID)
                );
            }
        } finally {
            cursor.close();
        }

        return userId;
    }

    // Check whether the supplied login information is valid.
    public boolean checkUser(
            String username,
            String password) {

        return getUserId(username, password) != -1;
    }

    /*
     * Save a new weight entry under the specified user's account.
     * The user ID is stored with the date and weight.
     */
    public boolean addWeight(
            int userId,
            String date,
            double weight) {

        if (userId <= 0) {
            return false;
        }

        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(WEIGHT_DATE, date);
        values.put(WEIGHT_VALUE, weight);
        values.put(USER_FOREIGN_KEY, userId);

        long result = db.insert(TABLE_WEIGHTS, null, values);

        return result != -1;
    }

    /*
     * Retrieve only the weight entries belonging to the logged-in user.
     * This prevents one account from viewing another account's records.
     */
    public Cursor getAllWeights(int userId) {

        SQLiteDatabase db = this.getReadableDatabase();

        return db.query(
                TABLE_WEIGHTS,
                null,
                USER_FOREIGN_KEY + "=?",
                new String[]{String.valueOf(userId)},
                null,
                null,
                WEIGHT_ID + " DESC"
        );
    }

    /*
     * Update a weight entry only when both the record ID and
     * the account ID match.
     */
    public boolean updateWeight(
            int id,
            int userId,
            String date,
            double weight) {

        if (userId <= 0) {
            return false;
        }

        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(WEIGHT_DATE, date);
        values.put(WEIGHT_VALUE, weight);

        int result = db.update(
                TABLE_WEIGHTS,
                values,
                WEIGHT_ID + "=? AND " + USER_FOREIGN_KEY + "=?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(userId)
                }
        );

        return result > 0;
    }

    /*
     * Delete a weight entry only if it belongs to the logged-in user.
     * Including the user ID prevents deletion of another user's record.
     */
    public boolean deleteWeight(
            int id,
            int userId) {

        if (userId <= 0) {
            return false;
        }

        SQLiteDatabase db = this.getWritableDatabase();

        int result = db.delete(
                TABLE_WEIGHTS,
                WEIGHT_ID + "=? AND " + USER_FOREIGN_KEY + "=?",
                new String[]{
                        String.valueOf(id),
                        String.valueOf(userId)
                }
        );

        return result > 0;
    }

    /*
     * Save a goal weight for one specific user.
     * The existing goal for that account is replaced without
     * affecting goals belonging to other users.
     */
    public boolean saveGoalWeight(
            int userId,
            double goalWeight) {

        if (userId <= 0 || goalWeight <= 0) {
            return false;
        }

        SQLiteDatabase db = this.getWritableDatabase();

        ContentValues values = new ContentValues();
        values.put(GOAL_WEIGHT, goalWeight);
        values.put(USER_FOREIGN_KEY, userId);

        // Replace the goal only when it belongs to this account.
        int updated = db.update(
                TABLE_GOALS,
                values,
                USER_FOREIGN_KEY + "=?",
                new String[]{String.valueOf(userId)}
        );

        // If the user does not have a goal yet, create one.
        if (updated == 0) {
            long result = db.insert(TABLE_GOALS, null, values);
            return result != -1;
        }

        return true;
    }

    /*
     * Retrieve the goal weight associated with one account.
     * Returns -1 when no goal has been saved.
     */
    public double getGoalWeight(int userId) {

        if (userId <= 0) {
            return -1;
        }

        SQLiteDatabase db = this.getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_GOALS,
                new String[]{GOAL_WEIGHT},
                USER_FOREIGN_KEY + "=?",
                new String[]{String.valueOf(userId)},
                null,
                null,
                null
        );

        double goalWeight = -1;

        try {
            if (cursor.moveToFirst()) {
                goalWeight = cursor.getDouble(
                        cursor.getColumnIndexOrThrow(GOAL_WEIGHT)
                );
            }
        } finally {
            cursor.close();
        }

        return goalWeight;
    }
}
