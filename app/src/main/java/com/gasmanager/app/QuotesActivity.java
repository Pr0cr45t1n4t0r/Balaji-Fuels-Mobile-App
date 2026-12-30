package com.gasmanager.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.Locale;

/** List of quotations made so far (stored on the office computer) and the button to make a new one. */
public class QuotesActivity extends Activity {
    private LinearLayout list;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.DARK);
        LinearLayout col = Ui.screen(this, "Quotations");
        col.addView(Ui.button(this, "+ Make a new quotation", Ui.GREEN, new Runnable() {
            @Override public void run() { startActivity(new Intent(QuotesActivity.this, QuoteEditActivity.class)); } }));
        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        col.addView(list);
    }

    @Override protected void onResume() {
        super.onResume();
        Net.run(this, new Net.Job<JSONArray>() {
            @Override public JSONArray run() throws Exception { return Net.get(QuotesActivity.this, "quotations").getJSONArray("quotations"); }
        }, new Net.Done<JSONArray>() {
            @Override public void done(JSONArray a, String err) {
                list.removeAllViews();
                if (err != null) { list.addView(Ui.text(QuotesActivity.this, err, 14, false, Ui.RED)); return; }
                if (a.length() == 0) list.addView(Ui.text(QuotesActivity.this, "No quotations yet.", 14, false, Ui.GREY));
                for (int i = 0; i < a.length(); i++) {
                    final JSONObject o = a.optJSONObject(i);
                    LinearLayout c = Ui.card(QuotesActivity.this);
                    c.addView(Ui.text(QuotesActivity.this, o.optString("ref") + "   " + o.optString("name"), 16, true, Ui.DARK));
                    c.addView(Ui.text(QuotesActivity.this, Ui.show(o.optString("date")) + "   |   valid till " + Ui.show(o.optString("valid_till"))
                            + "   |   Rs. " + String.format(Locale.US, "%.2f", o.optDouble("total")), 13, false, Ui.GREY));
                    c.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { actions(o); } });
                    list.addView(c);
                }
            }
        });
    }

    private void actions(final JSONObject o) {
        final int id = o.optInt("id");
        final String ref = o.optString("ref");
        new AlertDialog.Builder(this).setTitle(ref + " - " + o.optString("name"))
                .setItems(new String[]{"Open PDF", "Share PDF (WhatsApp, e-mail...)", "E-mail from the office program", "Edit", "Delete"}, new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int which) {
                        if (which == 0) Ui.pdfAction(QuotesActivity.this, "quotation.pdf?id=" + id, false, ref);
                        else if (which == 1) Ui.pdfAction(QuotesActivity.this, "quotation.pdf?id=" + id, true, "Quotation " + ref);
                        else if (which == 2) email(id);
                        else if (which == 3) startActivity(new Intent(QuotesActivity.this, QuoteEditActivity.class).putExtra("id", id));
                        else confirmDelete(id, ref);
                    }
                }).show();
    }

    private void email(final int id) {
        Ui.askEmail(this, "E-mail quotation", "", new Ui.Pick<String>() {
            @Override public void picked(String addr) {
                final JSONObject body = new JSONObject();
                try { body.put("id", id); body.put("to_email", addr); } catch (Exception e) { return; }
                Ui.toast(QuotesActivity.this, "Sending...");
                Net.run(QuotesActivity.this, new Net.Job<JSONObject>() {
                    @Override public JSONObject run() throws Exception { return Net.post(QuotesActivity.this, "email/quotation", body, true); }
                }, new Net.Done<JSONObject>() {
                    @Override public void done(JSONObject r, String err) { Ui.message(QuotesActivity.this, err == null ? "Sent" : "Not sent", err == null ? r.optString("message") : err); }
                });
            }
        });
    }

    private void confirmDelete(final int id, String ref) {
        new AlertDialog.Builder(this).setTitle("Delete " + ref + "?").setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", new DialogInterface.OnClickListener() {
                    @Override public void onClick(DialogInterface d, int w) {
                        final JSONObject body = new JSONObject();
                        try { body.put("id", id); } catch (Exception e) { return; }
                        Net.run(QuotesActivity.this, new Net.Job<JSONObject>() {
                            @Override public JSONObject run() throws Exception { return Net.post(QuotesActivity.this, "quotation/delete", body, true); }
                        }, new Net.Done<JSONObject>() {
                            @Override public void done(JSONObject r, String err) { if (err != null) Ui.message(QuotesActivity.this, "Not deleted", err); onResume(); }
                        });
                    }
                }).show();
    }
}
