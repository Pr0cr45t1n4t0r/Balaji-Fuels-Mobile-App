package com.gasmanager.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import org.json.JSONObject;

import java.util.Locale;

/** Ledger and other reports: open the PDF, share it (WhatsApp, e-mail...) or have the office program e-mail it. */
public class ReportsActivity extends Activity {
    private static final String[] NAMES = {"Customer ledger", "Dealer ledger", "Customer outstanding", "Dealer outstanding", "Stock register", "Cylinder stock ledger (date-wise, party-wise)"};
    private Spinner type;
    private TextView partyBox, fromBox, toBox, fromLbl, partyLbl;
    private Data.Party party;
    private LinearLayout emailBtnHolder;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.DARK);
        LinearLayout col = Ui.screen(this, "Ledger & reports");
        col.addView(Ui.label(this, "Report"));
        type = new Spinner(this);
        type.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, NAMES));
        col.addView(type);
        partyLbl = Ui.label(this, "Party");
        col.addView(partyLbl);
        partyBox = Ui.chooser(this, "Choose party...", new Runnable() { @Override public void run() { chooseParty(); } });
        col.addView(partyBox);
        fromLbl = Ui.label(this, "From");
        col.addView(fromLbl);
        fromBox = Ui.dateField(this, Ui.monthStart(), null);
        col.addView(fromBox);
        col.addView(Ui.label(this, "To / as on"));
        toBox = Ui.dateField(this, Ui.today(), null);
        col.addView(toBox);
        col.addView(Ui.button(this, "Open PDF", Ui.BLUE, new Runnable() { @Override public void run() { go(false); } }));
        col.addView(Ui.button(this, "Share PDF (WhatsApp, e-mail...)", Ui.GREEN, new Runnable() { @Override public void run() { go(true); } }));
        emailBtnHolder = new LinearLayout(this);
        emailBtnHolder.setOrientation(LinearLayout.VERTICAL);
        emailBtnHolder.addView(Ui.button(this, "E-mail this ledger from the office program", Ui.ORANGE, new Runnable() { @Override public void run() { email(); } }));
        col.addView(emailBtnHolder);
        type.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                boolean ledger = pos <= 1;
                partyLbl.setVisibility(ledger ? View.VISIBLE : View.GONE);
                partyBox.setVisibility(ledger ? View.VISIBLE : View.GONE);
                emailBtnHolder.setVisibility(ledger ? View.VISIBLE : View.GONE);
                boolean noFrom = pos == 2 || pos == 3;
                fromLbl.setVisibility(noFrom ? View.GONE : View.VISIBLE);
                fromBox.setVisibility(noFrom ? View.GONE : View.VISIBLE);
                party = null;
                partyBox.setText(pos == 0 ? "Choose customer..." : "Choose dealer...");
            }
            @Override public void onNothingSelected(AdapterView<?> p) { }
        });
    }

    private void chooseParty() {
        boolean cust = type.getSelectedItemPosition() == 0;
        Ui.pickFromList(this, cust ? "Customer" : "Dealer", cust ? Data.customers : Data.dealers, new Ui.Pick<Data.Party>() {
            @Override public void picked(Data.Party p) { party = p; partyBox.setText(p.name); }
        });
    }

    private void go(boolean share) {
        int t = type.getSelectedItemPosition();
        String from = Ui.dateOf(fromBox), to = Ui.dateOf(toBox), path;
        if (t <= 1) {
            if (party == null) { Ui.toast(this, "Choose the party first."); return; }
            path = "report/ledger.pdf?pid=" + party.id + "&from=" + from + "&to=" + to;
        } else if (t == 2 || t == 3) {
            path = "report/outstanding.pdf?kind=" + (t == 2 ? "P" : "D") + "&to=" + to;
        } else if (t == 4) {
            path = "report/stock.pdf?from=" + from + "&to=" + to;
        } else {
            path = "report/stockled.pdf?from=" + from + "&to=" + to;
        }
        Ui.pdfAction(this, path, share, NAMES[t] + " " + Ui.show(to));
    }

    private void email() {
        if (party == null) { Ui.toast(this, "Choose the party first."); return; }
        final String from = Ui.dateOf(fromBox), to = Ui.dateOf(toBox);
        Ui.askEmail(this, "E-mail ledger of " + party.name, party.email, new Ui.Pick<String>() {
            @Override public void picked(final String addr) {
                final JSONObject body = new JSONObject();
                try {
                    body.put("pid", party.id);
                    body.put("from", from);
                    body.put("to", to);
                    body.put("to_email", addr);
                    body.put("save", true);
                } catch (Exception e) { return; }
                Ui.toast(ReportsActivity.this, "Sending...");
                Net.run(ReportsActivity.this, new Net.Job<JSONObject>() {
                    @Override public JSONObject run() throws Exception { return Net.post(ReportsActivity.this, "email/ledger", body, true); }
                }, new Net.Done<JSONObject>() {
                    @Override public void done(JSONObject r, String err) { Ui.message(ReportsActivity.this, err == null ? "Sent" : "Not sent", err == null ? r.optString("message") : err); }
                });
            }
        });
    }
}
