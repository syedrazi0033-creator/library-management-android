package com.example.shelfwise;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.ContextMenu;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TabHost;
import android.widget.TextView;
import android.widget.Toast;

import androidx.drawerlayout.widget.DrawerLayout;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public final class MainActivity extends Activity implements BookAdapter.OnBookAction {
    private static final String SESSION = "shelfwise_session";
    private static final int CONTEXT_EDIT = 11;
    private static final int CONTEXT_DELETE = 12;
    private long userId;
    private String username;
    private LibraryDb database;
    private DrawerLayout drawer;
    private TabHost tabs;
    private ListView availableList;
    private ListView borrowedList;
    private BookAdapter availableAdapter;
    private BookAdapter borrowedAdapter;
    private Book contextBook;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        android.content.SharedPreferences session = getSharedPreferences(SESSION, MODE_PRIVATE);
        if (!session.contains("user_id")) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        userId = session.getLong("user_id", -1);
        username = session.getString("username", "Reader");
        database = new LibraryDb(this);
        setContentView(R.layout.activity_main);
        drawer = findViewById(R.id.drawer_layout);
        tabs = findViewById(android.R.id.tabhost);
        availableList = findViewById(R.id.list_available);
        borrowedList = findViewById(R.id.list_borrowed);
        availableAdapter = new BookAdapter(this, new ArrayList<>(), this);
        borrowedAdapter = new BookAdapter(this, new ArrayList<>(), this);
        availableList.setAdapter(availableAdapter);
        borrowedList.setAdapter(borrowedAdapter);
        registerForContextMenu(availableList);
        registerForContextMenu(borrowedList);

        TextView greeting = findViewById(R.id.greeting);
        greeting.setText("Welcome back, " + username + ".");
        findViewById(R.id.add_book).setOnClickListener(view -> editBook(null));
        findViewById(R.id.drawer_toggle).setOnClickListener(view -> drawer.openDrawer(Gravity.START));
        findViewById(R.id.nav_home).setOnClickListener(view -> navigateHome());
        findViewById(R.id.nav_catalog).setOnClickListener(view -> navigateCatalog());
        findViewById(R.id.nav_about).setOnClickListener(view -> showAbout());
        findViewById(R.id.nav_settings).setOnClickListener(view -> showSettings());
        findViewById(R.id.nav_logout).setOnClickListener(view -> logout());

        tabs.setup();
        tabs.addTab(tabs.newTabSpec("available").setIndicator("Available").setContent(R.id.list_available));
        tabs.addTab(tabs.newTabSpec("borrowed").setIndicator("Borrowed").setContent(R.id.list_borrowed));
        tabs.setCurrentTab(0);
        refreshBooks();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (availableAdapter != null) refreshBooks();
    }

    private void refreshBooks() {
        ArrayList<Book> available = database.getBooks(userId, false);
        ArrayList<Book> borrowed = database.getBooks(userId, true);
        if (getPreferences(MODE_PRIVATE).getBoolean("sort_title", false)) {
            Comparator<Book> byTitle = (left, right) -> left.title.compareToIgnoreCase(right.title);
            Collections.sort(available, byTitle);
            Collections.sort(borrowed, byTitle);
        }
        availableAdapter.clear();
        availableAdapter.addAll(available);
        borrowedAdapter.clear();
        borrowedAdapter.addAll(borrowed);
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, "Home");
        menu.add(0, 2, 1, "About");
        menu.add(0, 3, 2, "Settings");
        menu.add(0, 4, 3, "Logout");
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case 1: navigateHome(); return true;
            case 2: showAbout(); return true;
            case 3: showSettings(); return true;
            case 4: logout(); return true;
            default: return super.onOptionsItemSelected(item);
        }
    }

    @Override
    public void onCreateContextMenu(ContextMenu menu, View view, ContextMenu.ContextMenuInfo info) {
        super.onCreateContextMenu(menu, view, info);
        AdapterView.AdapterContextMenuInfo row = (AdapterView.AdapterContextMenuInfo) info;
        ListView list = (ListView) view;
        contextBook = (Book) list.getItemAtPosition(row.position);
        menu.setHeaderTitle(contextBook.title);
        menu.add(0, CONTEXT_EDIT, 0, "Edit");
        menu.add(0, CONTEXT_DELETE, 1, "Delete");
    }

    @Override
    public boolean onContextItemSelected(MenuItem item) {
        if (item.getItemId() == CONTEXT_EDIT && contextBook != null) {
            editBook(contextBook);
            return true;
        }
        if (item.getItemId() == CONTEXT_DELETE && contextBook != null) {
            confirmDelete(contextBook);
            return true;
        }
        return super.onContextItemSelected(item);
    }

    @Override
    public void onAction(Book book, int action) {
        if (action == BookAdapter.EDIT) editBook(book);
        else if (action == BookAdapter.DELETE) confirmDelete(book);
        else if (action == BookAdapter.TOGGLE_BORROWED) {
            if (!database.setBorrowed(userId, book.id, !book.borrowed)) {
                Toast.makeText(this, "Could not update this book.", Toast.LENGTH_SHORT).show();
                return;
            }
            refreshBooks();
        }
    }

    private void editBook(Book book) {
        LinearLayout form = new LinearLayout(this);
        form.setOrientation(LinearLayout.VERTICAL);
        int padding = dp(20);
        form.setPadding(padding, dp(8), padding, 0);
        EditText title = field("Book title", book == null ? "" : book.title);
        EditText author = field("Author", book == null ? "" : book.author);
        EditText isbn = field("ISBN (optional)", book == null ? "" : book.isbn);
        form.addView(title);
        form.addView(author);
        form.addView(isbn);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle(book == null ? "Add a book" : "Edit book")
                .setView(form).setNegativeButton("Cancel", null).setPositiveButton("Save", null).create();
        dialog.setOnShowListener(ignored -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
            if (title.getText().toString().trim().isEmpty()) {
                title.setError("Enter a title.");
                return;
            }
            if (author.getText().toString().trim().isEmpty()) {
                author.setError("Enter an author.");
                return;
            }
            Book value = book == null ? new Book(0, "", "", "", false) : book;
            if (!database.saveBook(userId, value, title.getText().toString(), author.getText().toString(),
                    isbn.getText().toString())) {
                Toast.makeText(this, "Could not save this book.", Toast.LENGTH_SHORT).show();
                return;
            }
            dialog.dismiss();
            refreshBooks();
        }));
        dialog.show();
    }

    private EditText field(String hint, String value) {
        EditText input = new EditText(this);
        input.setHint(hint);
        input.setSingleLine(true);
        input.setText(value);
        input.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)));
        return input;
    }

    private void confirmDelete(Book book) {
        new AlertDialog.Builder(this).setTitle("Delete this book?")
                .setMessage("“" + book.title + "” will be removed from your library.")
                .setNegativeButton("Cancel", null).setPositiveButton("Delete", (dialog, which) -> {
                    if (!database.deleteBook(userId, book.id)) {
                        Toast.makeText(this, "Could not delete this book.", Toast.LENGTH_SHORT).show();
                    }
                    refreshBooks();
                }).show();
    }

    private void showAbout() {
        closeDrawer();
        new AlertDialog.Builder(this).setTitle("About ShelfWise")
                .setMessage("A calm little home for your reading list. ShelfWise is a Java and XML Android project using SQLite, tabs, menus, and a navigation drawer.")
                .setPositiveButton("Done", null).show();
    }

    private void showSettings() {
        closeDrawer();
        CheckBox sort = new CheckBox(this);
        sort.setText("Sort books alphabetically");
        sort.setPadding(dp(20), dp(12), dp(20), dp(12));
        sort.setChecked(getPreferences(MODE_PRIVATE).getBoolean("sort_title", false));
        new AlertDialog.Builder(this).setTitle("Settings").setView(sort)
                .setNegativeButton("Cancel", null).setPositiveButton("Save", (dialog, which) -> {
                    getPreferences(MODE_PRIVATE).edit().putBoolean("sort_title", sort.isChecked()).apply();
                    refreshBooks();
                }).show();
    }

    private void navigateHome() {
        closeDrawer();
        tabs.setCurrentTab(0);
    }

    private void navigateCatalog() {
        closeDrawer();
        tabs.setCurrentTab(0);
    }

    private void closeDrawer() {
        if (drawer.isDrawerOpen(Gravity.START)) drawer.closeDrawer(Gravity.START);
    }

    private void logout() {
        getSharedPreferences(SESSION, MODE_PRIVATE).edit().clear().apply();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }
}
