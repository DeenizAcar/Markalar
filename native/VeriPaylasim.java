package __PAKET__;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import java.security.MessageDigest;

/**
 * Bu uygulamanın verilerini Sipariş Hazırlama ve Teslim Formu uygulamalarıyla paylaşır.
 * Sadece bu uygulamalar okuyabilir: çağıranın paket adı ve imza parmak izi kontrol edilir.
 * Veri, uygulamanın JS tarafında Capacitor Preferences'a ("CapacitorStorage") yazdığı JSON'dur.
 */
public class VeriPaylasim extends ContentProvider {

    private static final String ANAHTAR = "__ANAHTAR__";
    // { paket adı, imza sertifikasının SHA-256 parmak izi }
    private static final String[][] IZINLILER = {
            { "com.deenizacar.siparishazirlama", "4db5cfa222c17a7caa36075d7bbadf88c565e8a84722507234d071ed6d8ababf" },
            { "com.deenizacar.teslimformu", "44e107214752bf56f3bc7026aaee16eafa93d0ed132f62922373fb7d9f00c52f" },
    };

    @Override
    public boolean onCreate() { return true; }

    @Override
    public Bundle call(String method, String arg, Bundle extras) {
        if (!"oku".equals(method)) return null;
        if (!izinliMi()) throw new SecurityException("Bu veriyi okuma izni yok.");
        Context c = getContext();
        Bundle b = new Bundle();
        b.putString("veri", c.getSharedPreferences("CapacitorStorage", Context.MODE_PRIVATE).getString(ANAHTAR, null));
        return b;
    }

    private boolean izinliMi() {
        String paket = getCallingPackage();
        if (paket == null) return false;
        String beklenen = null;
        for (String[] iz : IZINLILER) if (iz[0].equals(paket)) beklenen = iz[1];
        if (beklenen == null) return false;
        try {
            PackageManager pm = getContext().getPackageManager();
            Signature[] imzalar;
            if (Build.VERSION.SDK_INT >= 28) {
                PackageInfo pi = pm.getPackageInfo(paket, PackageManager.GET_SIGNING_CERTIFICATES);
                SigningInfo si = pi.signingInfo;
                imzalar = si.hasMultipleSigners() ? si.getApkContentsSigners() : si.getSigningCertificateHistory();
            } else {
                imzalar = pm.getPackageInfo(paket, PackageManager.GET_SIGNATURES).signatures;
            }
            for (Signature s : imzalar) {
                byte[] d = MessageDigest.getInstance("SHA-256").digest(s.toByteArray());
                StringBuilder hex = new StringBuilder();
                for (byte x : d) hex.append(String.format("%02x", x));
                if (beklenen.equals(hex.toString())) return true;
            }
        } catch (Exception e) {
            return false;
        }
        return false;
    }

    @Override public Cursor query(Uri u, String[] p, String s, String[] a, String o) { return null; }
    @Override public String getType(Uri u) { return null; }
    @Override public Uri insert(Uri u, ContentValues v) { return null; }
    @Override public int delete(Uri u, String s, String[] a) { return 0; }
    @Override public int update(Uri u, ContentValues v, String s, String[] a) { return 0; }
}
