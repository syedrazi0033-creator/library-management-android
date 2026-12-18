package com.example.shelfwise;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class LibraryDb extends SQLiteOpenHelper {
    private static final String DB_NAME = "shelfwise.db";
    private static final int DB_VERSION = 1;
    private static final int HASH_ITERATIONS = 100_000;

    public LibraryDb(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE users (id INTEGER PRIMARY KEY AUTOINCREMENT, username TEXT NOT NULL UNIQUE, salt TEXT NOT NULL, password_hash TEXT NOT NULL)");
        db.execSQL("CREATE TABLE books (id INTEGER PRIMARY KEY AUTOINCREMENT, owner_id INTEGER NOT NULL, title TEXT NOT NULL, author TEXT NOT NULL, isbn TEXT NOT NULL DEFAULT '', borrowed INTEGER NOT NULL DEFAULT 0, FOREIGN KEY(owner_id) REFERENCES users(id) ON DELETE CASCADE)");
        db.execSQL("CREATE INDEX books_owner_status ON books(owner_id, borrowed)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 1) {
            onCreate(db);
        }
    }

    public long createAccount(String username, String password) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        ContentValues values = new ContentValues();
        values.put("username", username.trim());
        values.put("salt", Base64.getEncoder().encodeToString(salt));
        values.put("password_hash", hash(password, salt));
        try {
            return getWritableDatabase().insertOrThrow("users", null, values);
        } catch (SQLiteConstraintException duplicate) {
            return -1;
        }
    }

    public long authenticate(String username, String password) {
        try (Cursor cursor = getReadableDatabase().query("users", new String[]{"id", "salt", "password_hash"},
                "username = ? COLLATE NOCASE", new String[]{username.trim()}, null, null, null)) {
            if (!cursor.moveToFirst()) return -1;
            byte[] salt = Base64.getDecoder().decode(cursor.getString(1));
            byte[] expected = Base64.getDecoder().decode(cursor.getString(2));
            byte[] actual = Base64.getDecoder().decode(hash(password, salt));
            return MessageDigest.isEqual(expected, actual) ? cursor.getLong(0) : -1;
        }
    }

    public void seedBooks(long ownerId) {
        SQLiteDatabase db = getWritableDatabase();
        String[][] samples = {
                {"The Hobbit", "J.R.R. Tolkien", "9780547928227"},
                {"Pride and Prejudice", "Jane Austen", "9780141439518"},
                {"The Midnight Library", "Matt Haig", "9780525559474"},
                {"Atomic Habits", "James Clear", "9780735211292"},
                {"The Little Prince", "Antoine de Saint-Exupery", "9780156012195"}
        };
        for (String[] sample : samples) {
            ContentValues values = new ContentValues();
            values.put("owner_id", ownerId);
            values.put("title", sample[0]);
            values.put("author", sample[1]);
            values.put("isbn", sample[2]);
            db.insertOrThrow("books", null, values);
        }
    }

    public ArrayList<Book> getBooks(long ownerId, boolean borrowed) {
        ArrayList<Book> books = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query("books",
                new String[]{"id", "title", "author", "isbn", "borrowed"},
                "owner_id = ? AND borrowed = ?", new String[]{String.valueOf(ownerId), borrowed ? "1" : "0"},
                null, null, "title COLLATE NOCASE ASC")) {
            while (cursor.moveToNext()) {
                books.add(new Book(cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                        cursor.getString(3), cursor.getInt(4) == 1));
            }
        }
        return books;
    }

    public boolean saveBook(long ownerId, Book book, String title, String author, String isbn) {
        ContentValues values = new ContentValues();
        values.put("title", title.trim());
        values.put("author", author.trim());
        values.put("isbn", isbn.trim());
        SQLiteDatabase db = getWritableDatabase();
        if (book.id == 0) {
            values.put("owner_id", ownerId);
            return db.insert("books", null, values) != -1;
        }
        return db.update("books", values, "id = ? AND owner_id = ?",
                new String[]{String.valueOf(book.id), String.valueOf(ownerId)}) == 1;
    }

    public boolean deleteBook(long ownerId, long bookId) {
        return getWritableDatabase().delete("books", "id = ? AND owner_id = ?",
                new String[]{String.valueOf(bookId), String.valueOf(ownerId)}) == 1;
    }

    public boolean setBorrowed(long ownerId, long bookId, boolean borrowed) {
        ContentValues values = new ContentValues();
        values.put("borrowed", borrowed ? 1 : 0);
        return getWritableDatabase().update("books", values, "id = ? AND owner_id = ?",
                new String[]{String.valueOf(bookId), String.valueOf(ownerId)}) == 1;
    }

    private static String hash(String password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, HASH_ITERATIONS, 256);
        try {
            byte[] key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).getEncoded();
            return Base64.getEncoder().encodeToString(key);
        } catch (GeneralSecurityException error) {
            throw new IllegalStateException("Password hashing is unavailable", error);
        } finally {
            spec.clearPassword();
        }
    }
}
