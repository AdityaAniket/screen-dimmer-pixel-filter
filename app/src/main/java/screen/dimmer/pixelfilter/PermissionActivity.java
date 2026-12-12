package screen.dimmer.pixelfilter;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.View;

public class PermissionActivity extends Activity {
    public static final String LOG = "Pixel Filter"; //NON-NLS

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_permission);
        Log.d(LOG, "Permission activity started"); //NON-NLS
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Back from the settings page with the permission granted: start the filter and close.
        if (Settings.canDrawOverlays(this)) {
            startForegroundService(new Intent(this, FilterService.class));
            finish();
        }
    }

    public void openSettings(View v) {
        // Opens "Display over other apps" for this app directly.
        Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()));
        try {
            startActivity(intent);
        } catch (Exception e) {
            Log.d(LOG, "Direct overlay settings failed, opening generic page: " + e); //NON-NLS
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));
        }
    }
}
