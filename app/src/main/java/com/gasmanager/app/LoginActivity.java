package com.gasmanager.app;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

public class LoginActivity extends Activity {
    private EditText url, pw;
    private TextView status;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Ui.DARK);
        LinearLayout col = Ui.screen(this, "LPG Manager");
        col.addView(Ui.text(this, "Sign in to your office program", 17, true, Ui.DARK));
        col.addView(Ui.text(this, "The phone only shows and changes the data that is stored on the office computer. Nothing is kept on the phone.", 13, false, Ui.GREY));
        col.addView(Ui.label(this, "Server address"));
        url = Ui.edit(this, "http://192.168.1.25:8765/", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        String saved = Net.base(this);
        if (saved != null) url.setText(saved);
        col.addView(url);
        col.addView(Ui.label(this, "Password"));
        pw = Ui.edit(this, "program password", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        col.addView(pw);
        col.addView(Ui.button(this, "Login", Ui.BLUE, new Runnable() { @Override public void run() { login(); } }));
        status = Ui.text(this, "", 14, false, Ui.RED);
        status.setPadding(0, Ui.dp(this, 10), 0, 0);
        col.addView(status);
        if (Net.token(this) != null && saved != null) {                    // already logged in: go straight in
            status.setTextColor(Ui.GREY);
            status.setText("Connecting...");
            Data.load(this, new Net.Done<Boolean>() {
                @Override public void done(Boolean r, String err) {
                    if (err == null) enter(); else { status.setTextColor(Ui.RED); status.setText(err); }
                }
            });
        }
    }

    private void login() {
        final String base = Net.normalize(url.getText().toString());
        final String pass = pw.getText().toString();
        if (base.isEmpty() || pass.isEmpty()) { status.setText("Enter the server address and the password."); return; }
        status.setTextColor(Ui.GREY);
        status.setText("Signing in...");
        Net.save(this, base, null);
        Net.run(this, new Net.Job<String>() {
            @Override public String run() throws Exception {
                JSONObject body = new JSONObject();
                body.put("password", pass);
                body.put("device", Build.MODEL);
                return Net.post(LoginActivity.this, "login", body, false).getString("token");
            }
        }, new Net.Done<String>() {
            @Override public void done(String token, String err) {
                if (err != null) { status.setTextColor(Ui.RED); status.setText(err); return; }
                Net.save(LoginActivity.this, base, token);
                Data.load(LoginActivity.this, new Net.Done<Boolean>() {
                    @Override public void done(Boolean r, String e2) {
                        if (e2 != null) { status.setTextColor(Ui.RED); status.setText(e2); } else enter();
                    }
                });
            }
        });
    }

    private void enter() {
        startActivity(new Intent(this, HomeActivity.class));
        finish();
    }
}
