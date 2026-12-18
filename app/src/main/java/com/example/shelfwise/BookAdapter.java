package com.example.shelfwise;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.PopupMenu;
import android.widget.TextView;

import java.util.List;

public final class BookAdapter extends ArrayAdapter<Book> {
    public interface OnBookAction {
        void onAction(Book book, int action);
    }

    public static final int EDIT = 1;
    public static final int DELETE = 2;
    public static final int TOGGLE_BORROWED = 3;
    private final LayoutInflater inflater;
    private final OnBookAction listener;

    public BookAdapter(Context context, List<Book> books, OnBookAction listener) {
        super(context, 0, books);
        this.inflater = LayoutInflater.from(context);
        this.listener = listener;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        View row = convertView == null ? inflater.inflate(R.layout.row_book, parent, false) : convertView;
        Book book = getItem(position);
        if (book == null) return row;
        ((TextView) row.findViewById(R.id.book_title)).setText(book.title);
        ((TextView) row.findViewById(R.id.book_author)).setText("by " + book.author);
        TextView isbn = row.findViewById(R.id.book_isbn);
        isbn.setText(book.isbn.isEmpty() ? "ISBN not provided" : "ISBN  " + book.isbn);
        row.findViewById(R.id.book_more).setOnClickListener(view -> showPopup(view, book));
        return row;
    }

    private void showPopup(View anchor, Book book) {
        PopupMenu popup = new PopupMenu(getContext(), anchor);
        popup.getMenu().add(0, EDIT, 0, "Edit book");
        popup.getMenu().add(0, DELETE, 1, "Delete book");
        popup.getMenu().add(0, TOGGLE_BORROWED, 2, book.borrowed ? "Mark as returned" : "Mark as borrowed");
        popup.setOnMenuItemClickListener(item -> {
            listener.onAction(book, item.getItemId());
            return true;
        });
        popup.show();
    }
}
