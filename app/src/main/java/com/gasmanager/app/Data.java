package com.gasmanager.app;

import android.app.Activity;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Lists loaded from the server when the app opens (customers, dealers, cylinder items). Nothing is stored permanently on the phone. */
final class Data {
    static class Party {
        int id;
        String name = "", city = "", phone = "", email = "";
        @Override public String toString() { return name + (city.isEmpty() ? "" : "  (" + city + ")"); }
    }

    static class Item {
        int id;
        String name = "", hsn = "";
        double kg, gst;
        @Override public String toString() { return name; }
    }

    static String company = "LPG Manager", today = "";
    static final List<Item> items = new ArrayList<>();
    static final List<Party> customers = new ArrayList<>(), dealers = new ArrayList<>();

    private static List<Party> parties(JSONArray a) {
        List<Party> out = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o == null) continue;
            Party p = new Party();
            p.id = o.optInt("id");
            p.name = o.optString("name");
            p.city = o.optString("city");
            p.phone = o.optString("phone");
            p.email = o.optString("email");
            out.add(p);
        }
        return out;
    }

    static void load(final Activity a, final Net.Done<Boolean> done) {
        Net.run(a, new Net.Job<Boolean>() {
            @Override public Boolean run() throws Exception {
                JSONObject j = Net.get(a, "bootstrap");
                company = j.optString("company", company);
                today = j.optString("today", today);
                items.clear();
                JSONArray ia = j.optJSONArray("items");
                for (int i = 0; ia != null && i < ia.length(); i++) {
                    JSONObject o = ia.getJSONObject(i);
                    Item it = new Item();
                    it.id = o.optInt("id");
                    it.name = o.optString("name");
                    it.kg = o.optDouble("kg");
                    it.gst = o.optDouble("gst");
                    it.hsn = o.optString("hsn");
                    items.add(it);
                }
                customers.clear();
                customers.addAll(parties(j.optJSONArray("customers") == null ? new JSONArray() : j.optJSONArray("customers")));
                dealers.clear();
                dealers.addAll(parties(j.optJSONArray("dealers") == null ? new JSONArray() : j.optJSONArray("dealers")));
                return true;
            }
        }, done);
    }

    static Party find(List<Party> list, int id) {
        for (Party p : list) if (p.id == id) return p;
        return null;
    }
}
