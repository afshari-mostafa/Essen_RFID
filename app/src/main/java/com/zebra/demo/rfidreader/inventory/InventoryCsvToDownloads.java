package com.zebra.demo.rfidreader.inventory;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;

import com.zebra.demo.rfidreader.inventory.InventoryListItem;
import com.zebra.demo.rfidreader.inventory.ModifiedInventoryAdapter;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

public final class InventoryCsvToDownloads {

    public static final class Result {
        public final Uri uri; public final String displayName;
        Result(Uri u, String n){ uri = u; displayName = n; }
    }

    private InventoryCsvToDownloads(){}

    /** Saves CSV to Downloads via MediaStore (API 29+); EPC→ASCII, TID untouched */
    public static Result export(Context ctx, ModifiedInventoryAdapter adapter) throws Exception {
        if (adapter == null) throw new IllegalArgumentException("adapter is null");

        Map<String, Group> grouped = buildGrouped(adapter);   // EPC_ASCII -> {firstHex, DISTINCT TIDs}
        String csv = buildCsv(grouped);                       // TIDs written as-is (no conversion)

        String displayName = "inventory_epcASCII_hex_tid_grouped_" +
                new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".csv";

        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = ctx.getContentResolver();
            ContentValues values = new ContentValues();
            values.put(MediaStore.Downloads.DISPLAY_NAME, displayName);
            values.put(MediaStore.Downloads.MIME_TYPE, "text/csv");
            values.put(MediaStore.Downloads.IS_PENDING, 1);

            Uri collection = MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY);
            Uri itemUri = cr.insert(collection, values);
            if (itemUri == null) throw new IllegalStateException("Failed to create download entry");

            try (OutputStream os = cr.openOutputStream(itemUri, "w")) {
                os.write(csv.getBytes(StandardCharsets.UTF_8));
            }

            values.clear();
            values.put(MediaStore.Downloads.IS_PENDING, 0);
            cr.update(itemUri, values, null, null);

            return new Result(itemUri, displayName);
        } else {
            // Legacy ≤28 (not typical for MC3300x). Requires WRITE_EXTERNAL_STORAGE.
            java.io.File dir = android.os.Environment.getExternalStoragePublicDirectory(
                    android.os.Environment.DIRECTORY_DOWNLOADS);
            if (!dir.exists()) dir.mkdirs();
            java.io.File out = new java.io.File(dir, displayName);
            try (java.io.FileOutputStream fos = new java.io.FileOutputStream(out, false)) {
                fos.write(csv.getBytes(StandardCharsets.UTF_8));
            }
            return new Result(Uri.fromFile(out), displayName);
        }
    }

    // ---------- internals ----------
    private static final class Group {
        String firstHex;                        // raw EPC hex (first seen for this ASCII EPC)
        LinkedHashSet<String> tids = new LinkedHashSet<>(); // TIDs kept EXACTLY as read (no conversion)
    }

    private static Map<String, Group> buildGrouped(ModifiedInventoryAdapter adapter) {
        List<InventoryListItem> items = new ArrayList<>();
        synchronized (adapter) {
            for (int i = 0; i < adapter.getCount(); i++) items.add(adapter.getItem(i));
        }
        Map<String, Group> map = new LinkedHashMap<>();
        for (InventoryListItem it : items) {
            String epcHex = safe(it.getTagID());
            String epcAscii = hexToAsciiOrFallback(epcHex);   // ONLY EPC converted to ASCII
            if (epcAscii.isEmpty()) epcAscii = "(empty)";
            Group g = map.computeIfAbsent(epcAscii, k -> new Group());
            if (g.firstHex == null || g.firstHex.isEmpty()) g.firstHex = epcHex;

            String tid = safe(it.getMemoryBankData());        // TID used AS-IS
            if (!tid.isEmpty()) g.tids.add(tid);
        }
        return map;
    }

    private static String buildCsv(Map<String, Group> grouped) {
        StringBuilder sb = new StringBuilder(1024);

        // Column order: Item_Count first (per row)
        sb.append("Item_Count,EPC_ASCII,EPC_HEX,TIDs\n");

        for (Map.Entry<String, Group> e : grouped.entrySet()) {
            String epcAscii = e.getKey();
            Group g = e.getValue();
            int itemCount = g.tids.size();                 // distinct TIDs for this EPC
            String tidsJoined = String.join(";", g.tids);  // TIDs AS-IS (no ASCII conversion)

            sb.append(itemCount).append(',')
                    .append(csv(epcAscii)).append(',')
                    .append(csv(nullToEmpty(g.firstHex))).append(',')
                    .append(csv(tidsJoined)).append('\n');
        }

        return sb.toString();
    }



    // helpers
    private static String nullToEmpty(String s){ return s == null ? "" : s; }
    private static String safe(Object o){ return (o == null) ? "" : String.valueOf(o).trim(); }

    /** hex → ASCII (for EPC only); fallback if not valid hex. */
    private static String hexToAsciiOrFallback(String hexMaybe) {
        if (hexMaybe == null) return "";
        String hex = hexMaybe.replaceAll("\\s+","");
        if (hex.isEmpty() || (hex.length()%2)!=0 || !hex.matches("^[0-9A-Fa-f]+$")) return hexMaybe;
        try {
            int len = hex.length();
            byte[] data = new byte[len/2];
            for (int i=0;i<len;i+=2) {
                data[i/2] = (byte)((Character.digit(hex.charAt(i),16)<<4)
                        +  Character.digit(hex.charAt(i+1),16));
            }
            StringBuilder sb = new StringBuilder(data.length);
            for (byte b : data) {
                int c = b & 0xFF;
                sb.append((c>=32 && c<=126) ? (char)c : '.');
            }
            return sb.toString();
        } catch (Exception e){ return hexMaybe; }
    }

    private static String csv(String s){
        if (s == null) return "";
        boolean needs = s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r");
        if (needs){ s = s.replace("\"","\"\""); return "\"" + s + "\""; }
        return s;
    }
}
