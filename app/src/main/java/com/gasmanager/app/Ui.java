package com.gasmanager.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

/** Small helpers so every screen can be built in code (no layout files, no extra libraries). */
final class Ui {
    static final int BLUE = Color.parseColor("#1D4ED8"), DARK = Color.parseColor("#0B2A6F"), ORANGE = Color.parseColor("#FF8A1F"),
            BG = Color.parseColor("#EEF3FB"), GREEN = Color.parseColor("#15803D"), RED = Color.parseColor("#C62828"), GREY = Color.parseColor("#5B6780");

    interface Pick<T> { void picked(T value); }

    static int dp(Activity a, int v) { return (int) (v * a.getResources().getDisplayMetrics().density + 0.5f); }

    /** Standard screen: coloured title bar + scrolling column. Returns the column to add views to. */
    static LinearLayout screen(Activity a, String title) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        TextView bar = new TextView(a);
        bar.setText(title);
        bar.setTextColor(Color.WHITE);
        bar.setTextSize(19);
        bar.setTypeface(Typeface.DEFAULT_BOLD);
        bar.setBackgroundColor(DARK);
        bar.setPadding(dp(a, 16), dp(a, 14), dp(a, 16), dp(a, 14));
        root.addView(bar, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        View line = new View(a);
        line.setBackgroundColor(ORANGE);
        root.addView(line, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(a, 3)));
        ScrollView sv = new ScrollView(a);
        sv.setFillViewport(true);
        LinearLayout col = new LinearLayout(a);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(dp(a, 14), dp(a, 12), dp(a, 14), dp(a, 24));
        sv.addView(col, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(sv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        a.setContentView(root);
        return col;
    }

    static TextView text(Activity a, String s, int sp, boolean bold, int color) {
        TextView t = new TextView(a);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        return t;
    }

    static TextView label(Activity a, String s) {
        TextView t = text(a, s, 12, true, GREY);
        t.setPadding(0, dp(a, 10), 0, dp(a, 2));
        return t;
    }

    static GradientDrawable box(int fill, int stroke, int radiusDp, Activity a) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(fill);
        g.setCornerRadius(dp(a, radiusDp));
        if (stroke != 0) g.setStroke(dp(a, 1), stroke);
        return g;
    }

    static Button button(Activity a, String s, int color, final Runnable r) {
        Button b = new Button(a);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setTextSize(15);
        b.setBackground(box(color, 0, 10, a));
        b.setPadding(dp(a, 14), dp(a, 10), dp(a, 14), dp(a, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(a, 8);
        b.setLayoutParams(lp);
        b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { r.run(); } });
        return b;
    }

    /** A box that looks like an input field but opens a chooser when tapped. */
    static TextView chooser(Activity a, String hint, final Runnable r) {
        final TextView t = text(a, hint, 16, false, Color.parseColor("#222222"));
        t.setBackground(box(Color.WHITE, Color.parseColor("#C5D0E4"), 8, a));
        t.setPadding(dp(a, 12), dp(a, 12), dp(a, 12), dp(a, 12));
        t.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { r.run(); } });
        return t;
    }

    static EditText edit(Activity a, String hint, int inputType) {
        EditText e = new EditText(a);
        e.setHint(hint);
        e.setInputType(inputType);
        e.setTextSize(16);
        e.setSingleLine(inputType != (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE));
        e.setBackground(box(Color.WHITE, Color.parseColor("#C5D0E4"), 8, a));
        e.setPadding(dp(a, 12), dp(a, 10), dp(a, 12), dp(a, 10));
        return e;
    }

    static final int DEC = InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL, INT = InputType.TYPE_CLASS_NUMBER, TXT = InputType.TYPE_CLASS_TEXT;

    static LinearLayout row(Activity a) {
        LinearLayout r = new LinearLayout(a);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        return r;
    }

    static LinearLayout.LayoutParams weight(float w) { return new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w); }

    static LinearLayout card(Activity a) {
        LinearLayout c = new LinearLayout(a);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setBackground(box(Color.WHITE, Color.parseColor("#DBE4F3"), 12, a));
        c.setPadding(dp(a, 12), dp(a, 10), dp(a, 12), dp(a, 12));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(a, 10);
        c.setLayoutParams(lp);
        return c;
    }

    static void toast(Activity a, String s) { Toast.makeText(a, s, Toast.LENGTH_LONG).show(); }

    static void message(Activity a, String title, String msg) {
        new AlertDialog.Builder(a).setTitle(title).setMessage(msg).setPositiveButton("OK", null).show();
    }

    // ---- dates (shown as dd-MM-yyyy, kept as yyyy-MM-dd)
    static String today() { return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Calendar.getInstance().getTime()); }

    static String monthStart() {
        Calendar c = Calendar.getInstance();
        c.set(Calendar.DAY_OF_MONTH, 1);
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.getTime());
    }

    static String plusDays(String iso, int days) {
        try {
            Calendar c = Calendar.getInstance();
            c.setTime(new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso));
            c.add(Calendar.DAY_OF_MONTH, days);
            return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(c.getTime());
        } catch (Exception e) {
            return iso;
        }
    }

    static String show(String iso) {
        return iso != null && iso.length() == 10 ? iso.substring(8, 10) + "-" + iso.substring(5, 7) + "-" + iso.substring(0, 4) : (iso == null ? "" : iso);
    }

    /** A date field: tap to choose. The ISO date is kept in view.getTag(). */
    static TextView dateField(final Activity a, String iso, final Runnable onChange) {
        final TextView t = chooser(a, "", null);
        t.setTag(iso);
        t.setText(show(iso));
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String cur = (String) t.getTag();
                int y = Integer.parseInt(cur.substring(0, 4)), m = Integer.parseInt(cur.substring(5, 7)) - 1, d = Integer.parseInt(cur.substring(8, 10));
                new DatePickerDialog(a, new DatePickerDialog.OnDateSetListener() {
                    @Override public void onDateSet(android.widget.DatePicker p, int yy, int mm, int dd) {
                        String iso2 = String.format(Locale.US, "%04d-%02d-%02d", yy, mm + 1, dd);
                        t.setTag(iso2);
                        t.setText(show(iso2));
                        if (onChange != null) onChange.run();
                    }
                }, y, m, d).show();
            }
        });
        return t;
    }

    static String dateOf(TextView t) { return (String) t.getTag(); }

    // ---- choosers
    static <T> void pickFromList(final Activity a, String title, final List<T> all, final Pick<T> cb) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(a, 12), dp(a, 8), dp(a, 12), 0);
        final EditText search = edit(a, "Type to search", TXT);
        box.addView(search);
        final ListView lv = new ListView(a);
        final List<T> shown = new ArrayList<>(all);
        final ArrayAdapter<T> ad = new ArrayAdapter<>(a, android.R.layout.simple_list_item_1, shown);
        lv.setAdapter(ad);
        box.addView(lv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(a, 320)));
        final AlertDialog dlg = new AlertDialog.Builder(a).setTitle(title).setView(box).setNegativeButton("Cancel", null).create();
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int af) { }
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { }
            @Override public void afterTextChanged(Editable e) {
                String q = e.toString().trim().toLowerCase(Locale.getDefault());
                shown.clear();
                for (T x : all) if (q.isEmpty() || x.toString().toLowerCase(Locale.getDefault()).contains(q)) shown.add(x);
                ad.notifyDataSetChanged();
            }
        });
        lv.setOnItemClickListener(new android.widget.AdapterView.OnItemClickListener() {
            @Override public void onItemClick(android.widget.AdapterView<?> p, View v, int pos, long id) {
                dlg.dismiss();
                cb.picked(shown.get(pos));
            }
        });
        dlg.show();
    }

    static void askEmail(final Activity a, String title, String preset, final Pick<String> cb) {
        final EditText e = edit(a, "name@example.com", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        e.setText(preset == null ? "" : preset);
        LinearLayout box = new LinearLayout(a);
        box.setPadding(dp(a, 16), dp(a, 8), dp(a, 16), 0);
        box.addView(e, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        new AlertDialog.Builder(a).setTitle(title).setView(box).setNegativeButton("Cancel", null)
                .setPositiveButton("Send", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        String s = e.getText().toString().trim();
                        if (!s.contains("@")) toast(a, "Enter a valid e-mail address."); else cb.picked(s);
                    }
                }).show();
    }

    // ---- PDF open / share
    static void openPdf(Activity a, File f) {
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(PdfProvider.uriFor(f), "application/pdf");
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            a.startActivity(i);
        } catch (Exception e) {
            toast(a, "No PDF viewer found on this phone. Use Share instead.");
        }
    }

    static void sharePdf(Activity a, File f, String subject) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("application/pdf");
        i.putExtra(Intent.EXTRA_STREAM, PdfProvider.uriFor(f));
        i.putExtra(Intent.EXTRA_SUBJECT, subject);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        a.startActivity(Intent.createChooser(i, "Send PDF via"));
    }

    /** Downloads a PDF from the server, then opens or shares it. */
    static void pdfAction(final Activity a, final String path, final boolean share, final String subject) {
        toast(a, "Preparing PDF...");
        Net.run(a, new Net.Job<File>() { @Override public File run() throws Exception { return Net.downloadPdf(a, path); } },
                new Net.Done<File>() {
                    @Override public void done(File f, String err) {
                        if (err != null) message(a, "Could not get the PDF", err);
                        else if (share) sharePdf(a, f, subject);
                        else openPdf(a, f);
                    }
                });
    }
}
