package com.example.mod3asiasprings;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "WeightTracker.db";
    private static final int DATABASE_VERSION = 1;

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

    public DatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {

        // Stores usernames and passwords
        db.execSQL(
                "CREATE TABLE " + TABLE_USERS + " (" +
                        USER_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        USERNAME + " TEXT UNIQUE, " +
                        PASSWORD + " TEXT)"
        );

        // Stores daily weight entries
        db.execSQL(
                "CREATE TABLE " + TABLE_WEIGHTS + " (" +
                        WEIGHT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        WEIGHT_DATE + " TEXT, " +
                        WEIGHT_VALUE + " REAL)"
        );

        // Stores the user's goal weight
        db.execSQL(
                "CREATE TABLE " + TABLE_GOALS + " (" +
                        GOAL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        GOAL_WEIGHT + " REAL)"
        );
    }

    @Override
    public void onUpgrade(
            SQLiteDatabase db,
            int oldVersion,
            int newVersion) {

        db.execSQL(
                "DROP TABLE IF EXISTS " + TABLE_USERS
        );

        db.execSQL(
                "DROP TABLE IF EXISTS " + TABLE_WEIGHTS
        );

        db.execSQL(
                "DROP TABLE IF EXISTS " + TABLE_GOALS
        );

        onCreate(db);
    }

    // Add a new user
    public boolean addUser(
            String username,
            String password) {

        SQLiteDatabase db =
                this.getWritableDatabase();

        ContentValues values =
                new ContentValues();

        values.put(USERNAME, username);
        values.put(PASSWORD, password);

        long result =
                db.insert(TABLE_USERS, null, values);

        return result != -1;
    }

    // Check login information
    public boolean checkUser(
            String username,
            String password) {

        SQLiteDatabase db =
                this.getReadableDatabase();

        Cursor cursor = db.query(
                TABLE_USERS,
                null,
                USERNAME + "=? AND " + PASSWORD + "=?",
                new String[]{username, password},
                null,
                null,
                null
        );

        boolean userExists =
                cursor.getCount() > 0;

        cursor.close();

        return userExists;
    }

    // Create a weight entry
    public boolean addWeight(
            String date,
            double weight) {

        SQLiteDatabase db =
                this.getWritableDatabase();

        ContentValues values =
                new ContentValues();

        values.put(WEIGHT_DATE, date);
        values.put(WEIGHT_VALUE, weight);

        long result =
                db.insert(TABLE_WEIGHTS, null, values);

        return result != -1;
    }

    // Read all weight entries
    public Cursor getAllWeights() {

        SQLiteDatabase db =
                this.getReadableDatabase();

        return db.rawQuery(
                "SELECT * FROM " + TABLE_WEIGHTS +
                        " ORDER BY " + WEIGHT_ID + " DESC",
                null
        );
    }

    // Update an existing weight
    public boolean updateWeight(
            int id,
            String date,
            double weight) {

        SQLiteDatabase db =
                this.getWritableDatabase();

        ContentValues values =
                new ContentValues();

        values.put(WEIGHT_DATE, date);
        values.put(WEIGHT_VALUE, weight);

        int result = db.update(
                TABLE_WEIGHTS,
                values,
                WEIGHT_ID + "=?",
                new String[]{String.valueOf(id)}
        );

        return result > 0;
    }

    // Delete a weight entry
    public boolean deleteWeight(int id) {

        SQLiteDatabase db =
                this.getWritableDatabase();

        int result = db.delete(
                TABLE_WEIGHTS,
                WEIGHT_ID + "=?",
                new String[]{String.valueOf(id)}
        );

        return result > 0;
    }

    // Save goal weight
    public boolean saveGoalWeight(
            double goalWeight) {

        SQLiteDatabase db =
                this.getWritableDatabase();

        // Only keep one goal weight
        db.delete(TABLE_GOALS, null, null);

        ContentValues values =
                new ContentValues();

        values.put(GOAL_WEIGHT, goalWeight);

        long result =
                db.insert(TABLE_GOALS, null, values);

        return result != -1;
    }

    // Read goal weight
    public double getGoalWeight() {

        SQLiteDatabase db =
                this.getReadableDatabase();

        Cursor cursor = db.rawQuery(
                "SELECT " + GOAL_WEIGHT +
                        " FROM " + TABLE_GOALS +
                        " LIMIT 1",
                null
        );

        double goalWeight = -1;

        if (cursor.moveToFirst()) {
            goalWeight = cursor.getDouble(0);
        }

        cursor.close();

        return goalWeight;
    }
}

