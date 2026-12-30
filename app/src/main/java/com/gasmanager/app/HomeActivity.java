package com.gasmanager.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

public class HomeActivity extends Activity {
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.DARK);
        LinearLayout col = Ui.screen(this, Data.company);
        col.addView(Ui.text(this, "What do you want to do?", 16, true, Ui.DARK));
        tile(col, "Sale entry (despatch)", "Enter cylinders sent to a customer, or a sales return", Ui.BLUE, new Runnable() { @Override public void run() { entry("S"); } });
        tile(col, "Purchase entry", "Enter cylinders received from a dealer, or a purchase return", Ui.BLUE, new Runnable() { @Override public void run() { entry("P"); } });
        tile(col, "Ledger & reports", "Customer / dealer ledger, outstanding, stock - open, share or e-mail", Ui.GREEN, new Runnable() {
            @Override public void run() { startActivity(new Intent(HomeActivity.this, ReportsActivity.class)); } });
        tile(col, "Rate quotation", "Send a customer's current rate list as a PDF or e-mail", Ui.ORANGE, new Runnable() {
            @Override public void run() { startActivity(new Intent(HomeActivity.this, RateQuoteActivity.class)); } });
        tile(col, "Quotations", "Make a new quotation for any customer, send it, or open old ones", Ui.ORANGE, new Runnable() {
            @Override public void run() { startActivity(new Intent(HomeActivity.this, QuotesActivity.class)); } });
        col.addView(Ui.button(this, "Refresh customer list", Ui.GREY, new Runnable() {
            @Override public void run() {
                Data.load(HomeActivity.this, new Net.Done<Boolean>() {
                    @Override public void done(Boolean r, String err) { Ui.toast(HomeActivity.this, err != null ? err : "Lists refreshed (" + Data.customers.size() + " customers)."); }
                });
            }
        }));
        col.addView(Ui.button(this, "Change server / log out", Ui.GREY, new Runnable() {
            @Override public void run() {
                Net.logout(HomeActivity.this);
                startActivity(new Intent(HomeActivity.this, LoginActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK));
            }
        }));
    }

    private void entry(String kind) {
        startActivity(new Intent(this, EntryActivity.class).putExtra("kind", kind));
    }

    private void tile(LinearLayout col, String title, String sub, int color, final Runnable r) {
        LinearLayout c = Ui.card(this);
        c.setBackground(Ui.box(android.graphics.Color.WHITE, color, 12, this));
        c.addView(Ui.text(this, title, 17, true, color));
        c.addView(Ui.text(this, sub, 13, false, Ui.GREY));
        c.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { r.run(); } });
        col.addView(c);
    }
}
