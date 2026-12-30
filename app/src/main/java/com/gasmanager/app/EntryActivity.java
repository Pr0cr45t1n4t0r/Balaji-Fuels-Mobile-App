package com.gasmanager.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Sale (despatch) or purchase entry - the same entry the program's own screen makes, saved straight into the server database. */
public class EntryActivity extends Activity {
    private String kind;
    private boolean sale;
    private Data.Party party;
    private TextView partyBox, dateBox, totalBox, recentBox;
    private RadioButton returnRb;
    private EditText narr;
    private final List<EditText[]> fields = new ArrayList<>();      // per item: filled, empty, rate
    private final List<TextView> amounts = new ArrayList<>();
    private boolean settingRates;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.DARK);
        kind = "P".equals(getIntent().getStringExtra("kind")) ? "P" : "S";
        sale = kind.equals("S");
        LinearLayout col = Ui.screen(this, sale ? "Sale entry (despatch)" : "Purchase entry");

        RadioGroup rg = new RadioGroup(this);
        rg.setOrientation(RadioGroup.HORIZONTAL);
        RadioButton normal = new RadioButton(this);
        normal.setText(sale ? "Sale" : "Purchase");
        normal.setId(View.generateViewId());
        returnRb = new RadioButton(this);
        returnRb.setText(sale ? "Sales return" : "Purchase return");
        returnRb.setId(View.generateViewId());
        rg.addView(normal);
        rg.addView(returnRb);
        normal.setChecked(true);
        col.addView(rg);

        col.addView(Ui.label(this, "Date"));
        dateBox = Ui.dateField(this, Ui.today(), new Runnable() { @Override public void run() { loadRates(); } });
        col.addView(dateBox);
        col.addView(Ui.label(this, sale ? "Customer" : "Dealer"));
        partyBox = Ui.chooser(this, sale ? "Choose customer..." : "Choose dealer...", new Runnable() { @Override public void run() { chooseParty(); } });
        col.addView(partyBox);

        col.addView(Ui.label(this, "Cylinders  (filled / empty / rate per cylinder incl. GST)"));
        for (final Data.Item it : Data.items) {
            LinearLayout c = Ui.card(this);
            c.addView(Ui.text(this, it.name, 16, true, Ui.DARK));
            LinearLayout r = Ui.row(this);
            final EditText f = Ui.edit(this, sale ? "Filled sent" : "Filled recd", Ui.INT);
            final EditText e = Ui.edit(this, sale ? "Empty recd" : "Empty sent", Ui.INT);
            final EditText rt = Ui.edit(this, "Rate", Ui.DEC);
            r.addView(f, Ui.weight(1f));
            r.addView(e, Ui.weight(1f));
            r.addView(rt, Ui.weight(1.1f));
            c.addView(r);
            TextView am = Ui.text(this, "Amount: 0.00", 13, false, Ui.GREY);
            am.setGravity(android.view.Gravity.END);
            c.addView(am);
            col.addView(c);
            fields.add(new EditText[]{f, e, rt});
            amounts.add(am);
            TextWatcher tw = new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int a, int b2, int c2) { }
                @Override public void onTextChanged(CharSequence s, int a, int b2, int c2) { }
                @Override public void afterTextChanged(Editable ed) { calc(); }
            };
            f.addTextChangedListener(tw);
            rt.addTextChangedListener(tw);
            rt.addTextChangedListener(new TextWatcher() {                   // typing a rate by hand stops the automatic rate fill
                @Override public void beforeTextChanged(CharSequence s, int a, int b2, int c2) { }
                @Override public void onTextChanged(CharSequence s, int a, int b2, int c2) { }
                @Override public void afterTextChanged(Editable ed) { if (!settingRates) rt.setTag("manual"); }
            });
        }
        totalBox = Ui.text(this, "TOTAL: Rs. 0.00", 18, true, Ui.DARK);
        totalBox.setPadding(0, Ui.dp(this, 12), 0, 0);
        col.addView(totalBox);
        col.addView(Ui.label(this, "Narration (optional)"));
        narr = Ui.edit(this, "e.g. challan / vehicle no.", Ui.TXT);
        col.addView(narr);
        col.addView(Ui.button(this, "Save entry", Ui.GREEN, new Runnable() { @Override public void run() { confirmSave(); } }));
        col.addView(Ui.label(this, "Recent entries"));
        recentBox = Ui.text(this, "", 13, false, Ui.GREY);
        col.addView(recentBox);
        if (!sale) loadRates();
        loadRecent();
    }

    private void chooseParty() {
        Ui.pickFromList(this, sale ? "Customer" : "Dealer", sale ? Data.customers : Data.dealers, new Ui.Pick<Data.Party>() {
            @Override public void picked(Data.Party p) {
                party = p;
                partyBox.setText(p.name);
                loadRates();
            }
        });
    }

    private void loadRates() {
        if (sale && party == null) return;
        final String date = Ui.dateOf(dateBox);
        final int pid = party == null ? 0 : party.id;
        Net.run(this, new Net.Job<JSONObject>() {
            @Override public JSONObject run() throws Exception {
                return Net.get(EntryActivity.this, "rates?kind=" + kind + "&pid=" + pid + "&date=" + date).getJSONObject("rates");
            }
        }, new Net.Done<JSONObject>() {
            @Override public void done(JSONObject rates, String err) {
                if (err != null || rates == null) return;
                settingRates = true;
                for (int i = 0; i < Data.items.size(); i++) {
                    EditText rt = fields.get(i)[2];
                    if ("manual".equals(rt.getTag()) && rt.getText().length() > 0) continue;
                    double v = rates.optDouble(String.valueOf(Data.items.get(i).id), 0);
                    rt.setText(v > 0 ? trim(v) : "");
                    rt.setTag(null);
                }
                settingRates = false;
                calc();
            }
        });
    }

    private static String trim(double v) { return v == Math.rint(v) ? String.valueOf((long) v) : String.format(Locale.US, "%.2f", v); }

    private static double d(EditText e) {
        try { return Double.parseDouble(e.getText().toString().trim()); } catch (Exception x) { return 0; }
    }

    private double calc() {
        double t = 0;
        for (int i = 0; i < fields.size(); i++) {
            double a = d(fields.get(i)[0]) * d(fields.get(i)[2]);
            amounts.get(i).setText(String.format(Locale.US, "Amount: %.2f", a));
            t += a;
        }
        totalBox.setText(String.format(Locale.US, "%sTOTAL: Rs. %.2f", returnRb.isChecked() ? "RETURN CREDIT  " : "", t));
        return t;
    }

    private void confirmSave() {
        if (party == null) { Ui.toast(this, "Choose the " + (sale ? "customer" : "dealer") + " first."); return; }
        boolean any = false;
        for (EditText[] f : fields) if (d(f[0]) != 0 || d(f[1]) != 0) any = true;
        if (!any) { Ui.toast(this, "Enter at least one quantity."); return; }
        String what = returnRb.isChecked() ? (sale ? "sales return" : "purchase return") : (sale ? "sale" : "purchase");
        new AlertDialog.Builder(this).setTitle("Save " + what + "?")
                .setMessage(party.name + "\n" + Ui.show(Ui.dateOf(dateBox)) + "\n" + String.format(Locale.US, "Total Rs. %.2f", calc()))
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", new DialogInterface.OnClickListener() { @Override public void onClick(DialogInterface dd, int w) { save(); } }).show();
    }

    private void save() {
        final JSONObject body = new JSONObject();
        try {
            body.put("kind", kind);
            body.put("mode", returnRb.isChecked() ? "R" : "S");
            body.put("date", Ui.dateOf(dateBox));
            body.put("party_id", party.id);
            body.put("narr", narr.getText().toString().trim());
            JSONArray lines = new JSONArray();
            for (int i = 0; i < Data.items.size(); i++) {
                EditText[] f = fields.get(i);
                if (d(f[0]) == 0 && d(f[1]) == 0) continue;
                JSONObject l = new JSONObject();
                l.put("item_id", Data.items.get(i).id);
                l.put("filled", (long) d(f[0]));
                l.put("empty", (long) d(f[1]));
                l.put("rate", d(f[2]));
                lines.put(l);
            }
            body.put("lines", lines);
        } catch (Exception e) {
            Ui.toast(this, "Could not build the entry.");
            return;
        }
        Net.run(this, new Net.Job<JSONObject>() {
            @Override public JSONObject run() throws Exception { return Net.post(EntryActivity.this, "entry", body, true); }
        }, new Net.Done<JSONObject>() {
            @Override public void done(JSONObject r, String err) {
                if (err != null) { Ui.message(EntryActivity.this, "Not saved", err); return; }
                Ui.message(EntryActivity.this, "Saved", r.optString("message") + String.format(Locale.US, "\nAmount Rs. %.2f", r.optDouble("amount")));
                for (EditText[] f : fields) { f[0].setText(""); f[1].setText(""); }
                narr.setText("");
                returnRb.setChecked(false);
                calc();
                loadRecent();
            }
        });
    }

    private void loadRecent() {
        Net.run(this, new Net.Job<JSONArray>() {
            @Override public JSONArray run() throws Exception { return Net.get(EntryActivity.this, "recent?kind=" + kind + "&limit=10").getJSONArray("entries"); }
        }, new Net.Done<JSONArray>() {
            @Override public void done(JSONArray a, String err) {
                if (a == null) return;
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < a.length(); i++) {
                    JSONObject o = a.optJSONObject(i);
                    sb.append("#").append(o.optInt("no")).append("  ").append(Ui.show(o.optString("date"))).append("  ").append(o.optString("party"))
                            .append("\n     ").append(o.optString("detail")).append("   Rs. ").append(String.format(Locale.US, "%.2f", o.optDouble("amount"))).append("\n");
                }
                recentBox.setText(sb.length() == 0 ? "No entries yet." : sb.toString());
            }
        });
    }
}
