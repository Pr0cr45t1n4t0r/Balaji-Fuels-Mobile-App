package com.gasmanager.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Make (or change) a quotation. It is saved in the office program's database, so it also appears on the computer. */
public class QuoteEditActivity extends Activity {
    private int quoteId;
    private Data.Party party;
    private TextView partyBox, dateBox, validBox, totalBox;
    private EditText name, phone, email, address, subject, narr;
    private LinearLayout linesBox;
    private JSONObject rates = new JSONObject();
    private boolean settingRate;
    private final List<Line> lines = new ArrayList<>();

    private class Line {
        int itemId;
        String hsn = "";
        EditText descr, qty, rate, gst;
        boolean manualRate;
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.DARK);
        quoteId = getIntent().getIntExtra("id", 0);
        LinearLayout col = Ui.screen(this, quoteId > 0 ? "Edit quotation" : "New quotation");
        col.addView(Ui.label(this, "Existing customer (optional - fills the details and rates)"));
        partyBox = Ui.chooser(this, "Choose customer...", new Runnable() { @Override public void run() { chooseParty(); } });
        col.addView(partyBox);
        col.addView(Ui.label(this, "Name on quotation"));
        name = Ui.edit(this, "Customer / company name", Ui.TXT);
        col.addView(name);
        LinearLayout r1 = Ui.row(this);
        phone = Ui.edit(this, "Phone", InputType.TYPE_CLASS_PHONE);
        email = Ui.edit(this, "E-mail", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        r1.addView(phone, Ui.weight(1f));
        r1.addView(email, Ui.weight(1.3f));
        col.addView(Ui.label(this, "Phone / e-mail"));
        col.addView(r1);
        col.addView(Ui.label(this, "Address"));
        address = Ui.edit(this, "Address", Ui.TXT);
        col.addView(address);
        LinearLayout r2 = Ui.row(this);
        LinearLayout c1 = new LinearLayout(this), c2 = new LinearLayout(this);
        c1.setOrientation(LinearLayout.VERTICAL);
        c2.setOrientation(LinearLayout.VERTICAL);
        dateBox = Ui.dateField(this, Ui.today(), new Runnable() { @Override public void run() { loadRates(); } });
        validBox = Ui.dateField(this, Ui.plusDays(Ui.today(), 15), null);
        c1.addView(Ui.label(this, "Date"));
        c1.addView(dateBox);
        c2.addView(Ui.label(this, "Valid till"));
        c2.addView(validBox);
        r2.addView(c1, Ui.weight(1f));
        r2.addView(c2, Ui.weight(1f));
        col.addView(r2);
        col.addView(Ui.label(this, "Subject"));
        subject = Ui.edit(this, "Subject", Ui.TXT);
        subject.setText("Quotation for supply of LPG cylinders");
        col.addView(subject);
        col.addView(Ui.label(this, "Items  (rate is per unit, including GST)"));
        linesBox = new LinearLayout(this);
        linesBox.setOrientation(LinearLayout.VERTICAL);
        col.addView(linesBox);
        col.addView(Ui.button(this, "+ Add item", Ui.BLUE, new Runnable() { @Override public void run() { addLine(null); } }));
        totalBox = Ui.text(this, "TOTAL: Rs. 0.00", 18, true, Ui.DARK);
        totalBox.setPadding(0, Ui.dp(this, 12), 0, 0);
        col.addView(totalBox);
        col.addView(Ui.label(this, "Note on the quotation (optional)"));
        narr = Ui.edit(this, "e.g. delivery in 2 days", Ui.TXT);
        col.addView(narr);
        col.addView(Ui.button(this, "Save quotation", Ui.GREEN, new Runnable() { @Override public void run() { save(); } }));
        if (quoteId > 0) loadQuote(); else addLine(null);
    }

    private static String trim(double v) { return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.US, "%.2f", v); }

    private static double d(EditText e) {
        try { return Double.parseDouble(e.getText().toString().trim()); } catch (Exception x) { return 0; }
    }

    private void chooseParty() {
        Ui.pickFromList(this, "Customer", Data.customers, new Ui.Pick<Data.Party>() {
            @Override public void picked(Data.Party p) {
                party = p;
                partyBox.setText(p.name);
                name.setText(p.name);
                if (!p.phone.isEmpty()) phone.setText(p.phone);
                if (!p.email.isEmpty()) email.setText(p.email);
                loadRates();
            }
        });
    }

    private void loadRates() {
        if (party == null) return;
        final String date = Ui.dateOf(dateBox);
        final int pid = party.id;
        Net.run(this, new Net.Job<JSONObject>() {
            @Override public JSONObject run() throws Exception { return Net.get(QuoteEditActivity.this, "rates?pid=" + pid + "&date=" + date).getJSONObject("rates"); }
        }, new Net.Done<JSONObject>() {
            @Override public void done(JSONObject r, String err) {
                if (r == null) return;
                rates = r;
                for (Line l : lines) applyRate(l);
                total();
            }
        });
    }

    private void applyRate(Line l) {
        if (l.itemId == 0 || l.manualRate) return;
        double v = rates.optDouble(String.valueOf(l.itemId), 0);
        if (v > 0) { settingRate = true; l.rate.setText(trim(v)); settingRate = false; }
    }

    private void addLine(JSONObject o) {
        final Line l = new Line();
        LinearLayout c = Ui.card(this);
        l.descr = Ui.edit(this, "Description (type, or pick an item)", Ui.TXT);
        c.addView(l.descr);
        LinearLayout r = Ui.row(this);
        l.qty = Ui.edit(this, "Qty", Ui.DEC);
        l.rate = Ui.edit(this, "Rate", Ui.DEC);
        l.gst = Ui.edit(this, "GST %", Ui.DEC);
        r.addView(l.qty, Ui.weight(1f));
        r.addView(l.rate, Ui.weight(1.2f));
        r.addView(l.gst, Ui.weight(0.9f));
        c.addView(r);
        LinearLayout r2 = Ui.row(this);
        r2.addView(Ui.button(this, "Pick cylinder item", Ui.GREY, new Runnable() {
            @Override public void run() {
                Ui.pickFromList(QuoteEditActivity.this, "Item", Data.items, new Ui.Pick<Data.Item>() {
                    @Override public void picked(Data.Item it) {
                        l.itemId = it.id;
                        l.hsn = it.hsn;
                        l.descr.setText(it.name);
                        l.gst.setText(trim(it.gst));
                        l.manualRate = false;
                        applyRate(l);
                        total();
                    }
                });
            }
        }), Ui.weight(1f));
        r2.addView(Ui.button(this, "Remove", Ui.RED, new Runnable() {
            @Override public void run() { lines.remove(l); linesBox.removeView((View) l.descr.getParent().getParent()); total(); }
        }), Ui.weight(0.7f));
        c.addView(r2);
        linesBox.addView(c);
        lines.add(l);
        TextWatcher tw = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c2) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c2) { }
            @Override public void afterTextChanged(Editable e) { total(); }
        };
        l.qty.addTextChangedListener(tw);
        l.rate.addTextChangedListener(tw);
        l.rate.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c2) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c2) { }
            @Override public void afterTextChanged(Editable e) { if (!settingRate) l.manualRate = true; }
        });
        if (o != null) {
            l.itemId = o.optInt("item_id");
            l.hsn = o.optString("hsn");
            l.descr.setText(o.optString("descr"));
            l.qty.setText(trim(o.optDouble("qty")));
            settingRate = true;
            l.rate.setText(trim(o.optDouble("rate")));
            settingRate = false;
            l.gst.setText(trim(o.optDouble("gst")));
            l.manualRate = true;
        }
    }

    private void total() {
        double t = 0;
        for (Line l : lines) t += d(l.qty) * d(l.rate);
        totalBox.setText(String.format(Locale.US, "TOTAL: Rs. %.2f", t));
    }

    private void loadQuote() {
        Net.run(this, new Net.Job<JSONObject>() {
            @Override public JSONObject run() throws Exception { return Net.get(QuoteEditActivity.this, "quotation?id=" + quoteId).getJSONObject("quotation"); }
        }, new Net.Done<JSONObject>() {
            @Override public void done(JSONObject q, String err) {
                if (err != null) { Ui.message(QuoteEditActivity.this, "Could not load", err); return; }
                int pid = q.optInt("party_id");
                party = pid > 0 ? Data.find(Data.customers, pid) : null;
                if (party != null) partyBox.setText(party.name);
                name.setText(q.optString("name"));
                phone.setText(q.optString("phone"));
                email.setText(q.optString("email"));
                address.setText(q.optString("address"));
                subject.setText(q.optString("subject"));
                narr.setText(q.optString("narr"));
                dateBox.setTag(q.optString("date"));
                dateBox.setText(Ui.show(q.optString("date")));
                validBox.setTag(q.optString("valid_till"));
                validBox.setText(Ui.show(q.optString("valid_till")));
                JSONArray ls = q.optJSONArray("lines");
                for (int i = 0; ls != null && i < ls.length(); i++) addLine(ls.optJSONObject(i));
                if (lines.isEmpty()) addLine(null);
                total();
            }
        });
    }

    private void save() {
        final JSONObject body = new JSONObject();
        try {
            if (quoteId > 0) body.put("id", quoteId);
            body.put("date", Ui.dateOf(dateBox));
            body.put("valid_till", Ui.dateOf(validBox));
            body.put("party_id", party == null ? 0 : party.id);
            body.put("name", name.getText().toString().trim());
            body.put("phone", phone.getText().toString().trim());
            body.put("email", email.getText().toString().trim());
            body.put("address", address.getText().toString().trim());
            body.put("subject", subject.getText().toString().trim());
            body.put("narr", narr.getText().toString().trim());
            JSONArray arr = new JSONArray();
            for (Line l : lines) {
                if (l.descr.getText().toString().trim().isEmpty() && d(l.qty) == 0 && d(l.rate) == 0) continue;
                JSONObject o = new JSONObject();
                o.put("item_id", l.itemId);
                o.put("descr", l.descr.getText().toString().trim());
                o.put("hsn", l.hsn);
                o.put("qty", d(l.qty));
                o.put("rate", d(l.rate));
                o.put("gst", d(l.gst));
                arr.put(o);
            }
            body.put("lines", arr);
        } catch (Exception e) {
            Ui.toast(this, "Could not build the quotation.");
            return;
        }
        Net.run(this, new Net.Job<JSONObject>() {
            @Override public JSONObject run() throws Exception { return Net.post(QuoteEditActivity.this, "quotation", body, true); }
        }, new Net.Done<JSONObject>() {
            @Override public void done(JSONObject r, String err) {
                if (err != null) { Ui.message(QuoteEditActivity.this, "Not saved", err); return; }
                quoteId = r.optInt("id");
                final String ref = r.optString("ref");
                new AlertDialog.Builder(QuoteEditActivity.this).setTitle(ref + " saved")
                        .setItems(new String[]{"Open PDF", "Share PDF (WhatsApp, e-mail...)", "Close"}, new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int which) {
                                if (which == 0) Ui.pdfAction(QuoteEditActivity.this, "quotation.pdf?id=" + quoteId, false, ref);
                                else if (which == 1) Ui.pdfAction(QuoteEditActivity.this, "quotation.pdf?id=" + quoteId, true, "Quotation " + ref);
                                else finish();
                            }
                        }).show();
            }
        });
    }
}
