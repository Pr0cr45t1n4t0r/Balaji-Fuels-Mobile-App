package com.gasmanager.app;

import android.app.Activity;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

/** The customer's current rate list as a PDF quotation - open, share, or e-mail from the office program. */
public class RateQuoteActivity extends Activity {
    private TextView partyBox, dateBox;
    private Data.Party party;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.DARK);
        LinearLayout col = Ui.screen(this, "Rate quotation");
        col.addView(Ui.text(this, "Sends the rates saved for the customer (Party Rate Entry) that are in force on the chosen date.", 13, false, Ui.GREY));
        col.addView(Ui.label(this, "Customer"));
        partyBox = Ui.chooser(this, "Choose customer...", new Runnable() {
            @Override public void run() {
                Ui.pickFromList(RateQuoteActivity.this, "Customer", Data.customers, new Ui.Pick<Data.Party>() {
                    @Override public void picked(Data.Party p) { party = p; partyBox.setText(p.name); }
                });
            }
        });
        col.addView(partyBox);
        col.addView(Ui.label(this, "Rates effective on"));
        dateBox = Ui.dateField(this, Ui.today(), null);
        col.addView(dateBox);
        col.addView(Ui.button(this, "Open PDF", Ui.BLUE, new Runnable() { @Override public void run() { pdf(false); } }));
        col.addView(Ui.button(this, "Share PDF (WhatsApp, e-mail...)", Ui.GREEN, new Runnable() { @Override public void run() { pdf(true); } }));
        col.addView(Ui.button(this, "E-mail from the office program", Ui.ORANGE, new Runnable() { @Override public void run() { email(); } }));
    }

    private void pdf(boolean share) {
        if (party == null) { Ui.toast(this, "Choose the customer first."); return; }
        Ui.pdfAction(this, "ratequote.pdf?pid=" + party.id + "&date=" + Ui.dateOf(dateBox), share, "Rate quotation - " + party.name);
    }

    private void email() {
        if (party == null) { Ui.toast(this, "Choose the customer first."); return; }
        Ui.askEmail(this, "E-mail rate quotation to " + party.name, party.email, new Ui.Pick<String>() {
            @Override public void picked(final String addr) {
                final JSONObject body = new JSONObject();
                try {
                    body.put("pid", party.id);
                    body.put("date", Ui.dateOf(dateBox));
                    body.put("to_email", addr);
                } catch (Exception e) { return; }
                Ui.toast(RateQuoteActivity.this, "Sending...");
                Net.run(RateQuoteActivity.this, new Net.Job<JSONObject>() {
                    @Override public JSONObject run() throws Exception { return Net.post(RateQuoteActivity.this, "email/ratequote", body, true); }
                }, new Net.Done<JSONObject>() {
                    @Override public void done(JSONObject r, String err) { Ui.message(RateQuoteActivity.this, err == null ? "Sent" : "Not sent", err == null ? r.optString("message") : err); }
                });
            }
        });
    }
}
