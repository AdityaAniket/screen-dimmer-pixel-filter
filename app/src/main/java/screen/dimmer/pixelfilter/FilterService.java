package screen.dimmer.pixelfilter;

import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Point;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.service.quicksettings.TileService;
import android.util.Log;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.ImageView;


public class FilterService extends Service implements SensorEventListener {
    public static final String LOG = "Pixel Filter"; //NON-NLS

    // Since Android 12 a touch-through (FLAG_NOT_TOUCHABLE) TYPE_APPLICATION_OVERLAY window must have
    // alpha <= 0.8, otherwise the system blocks every touch that goes through it. Stay just below.
    private static final float OVERLAY_ALPHA = 0.79f;
    // The window is made larger than the screen on every side so that rounded/curved edges,
    // the camera cut-out and system bars are always covered. Multiple of 8 = keeps the pattern phase.
    private static final int OVERSIZE = 64;

    private WindowManager windowManager;
    private boolean usingAccessibility = false;
    private ImageView view = null;
    private Bitmap bmp;
    private Handler handler;

    private boolean destroyed = false;
    private boolean intentProcessed = false;
    public static boolean running = false;
    public static MainActivity gui = null;
    private static FilterService current = null;

    private SensorManager sensors = null;
    private Sensor lightSensor = null;
    private ScreenOffReceiver screenOffReceiver = null;

    private int startCounter = 0;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        running = true;
        current = this;
        handler = new Handler(Looper.getMainLooper());
        MainActivity guiCopy = gui;
        if (guiCopy != null) {
            guiCopy.updateCheckbox();
        }

        Log.d(LOG, "Service started"); //NON-NLS
        Cfg.Init(this);

        if (Cfg.UseLightSensor) {
            sensors = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
            lightSensor = sensors.getDefaultSensor(Sensor.TYPE_LIGHT);
            if (lightSensor != null) {
                StartSensor.get().registerListener(sensors, this, lightSensor, 1200000, 1000000);
            }

            IntentFilter filter = new IntentFilter(Intent.ACTION_SCREEN_ON);
            filter.addAction(Intent.ACTION_SCREEN_OFF);
            screenOffReceiver = new ScreenOffReceiver();
            if (Build.VERSION.SDK_INT >= 33) {
                registerReceiver(screenOffReceiver, filter, Context.RECEIVER_NOT_EXPORTED);
            } else {
                registerReceiver(screenOffReceiver, filter);
            }
        } else {
            startFilter();
        }
        Cfg.WasEnabled = true;
        Cfg.Save(this);
        refreshTile();
    }

    /** Called by PixelAccessibilityService when it connects or disconnects. */
    static void accessibilityChanged() {
        FilterService s = current;
        if (s != null && s.view != null) {
            s.stopFilter();
            s.startFilter();
        }
    }

    private void refreshTile() {
        try {
            TileService.requestListeningState(this, new ComponentName(this, QuickSettingsTileService.class));
        } catch (Exception e) {
            Log.d(LOG, "Cannot refresh tile: " + e); //NON-NLS
        }
    }

    public void startFilter() {
        if (view != null) {
            return;
        }

        PixelAccessibilityService a11y = PixelAccessibilityService.instance;
        usingAccessibility = Cfg.UseAccessibility && a11y != null;

        if (!usingAccessibility && !Settings.canDrawOverlays(this)) {
            askForOverlayPermission();
            return;
        }

        if (usingAccessibility) {
            windowManager = (WindowManager) a11y.getSystemService(WINDOW_SERVICE);
        } else {
            windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        }

        bmp = Bitmap.createBitmap(Grids.GridSideSize, Grids.GridSideSize, Bitmap.Config.ARGB_8888);
        // No density scaling: one bitmap pixel must be exactly one physical screen pixel.
        bmp.setDensity(Bitmap.DENSITY_NONE);

        ImageView newView = new ImageView(this);
        updatePattern();
        newView.setBackground(makeDrawable());

        try {
            windowManager.addView(newView, getLayoutParams());
        } catch (Exception e) {
            Log.d(LOG, "Cannot add overlay window: " + e); //NON-NLS
            askForOverlayPermission();
            return;
        }
        view = newView;

        startCounter++;
        final int handlerStartCounter = startCounter;
        handler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (view == null || destroyed || handlerStartCounter != startCounter) {
                    return;
                }
                updatePattern();
                view.setBackground(makeDrawable());
                handler.postDelayed(this, Grids.ShiftTimeouts[Cfg.ShiftTimeoutIdx]);
            }
        }, Grids.ShiftTimeouts[Cfg.ShiftTimeoutIdx]);
    }

    private void askForOverlayPermission() {
        running = false;
        view = null;
        Log.d(LOG, "Overlay permission not granted - launching permission activity"); //NON-NLS
        try {
            Intent intent = new Intent(this, PermissionActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
        } catch (Exception e) {
            Log.d(LOG, "Cannot start permission activity: " + e); //NON-NLS
        }
        stopSelf();
    }

    public void stopFilter() {
        startCounter++;
        if (view == null) {
            return;
        }
        try {
            windowManager.removeView(view);
        } catch (Exception e) {
            Log.d(LOG, "removeView failed (window already gone?): " + e); //NON-NLS
        }
        view = null;
    }

    private BitmapDrawable makeDrawable() {
        BitmapDrawable draw = new BitmapDrawable(getResources(), bmp);
        draw.setTileModeXY(Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
        draw.setFilterBitmap(false);
        draw.setAntiAlias(false);
        return draw;
    }

    @SuppressWarnings("deprecation")
    private WindowManager.LayoutParams getLayoutParams() {
        Point real = new Point();
        windowManager.getDefaultDisplay().getRealSize(real);

        int type = usingAccessibility
                ? WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
                : WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY;

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                real.x + 2 * OVERSIZE,
                real.y + 2 * OVERSIZE,
                type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE |
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE |
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN |
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS |
                        WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
                PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.TOP | Gravity.LEFT;
        params.x = -OVERSIZE;
        params.y = -OVERSIZE;
        params.setTitle("PixelFilter"); //NON-NLS
        // Accessibility overlays are "trusted" for touch purposes, so they can be fully opaque.
        params.alpha = usingAccessibility ? 1.0f : OVERLAY_ALPHA;

        if (Build.VERSION.SDK_INT >= 30) {
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS;
            params.setFitInsetsTypes(0);
        } else if (Build.VERSION.SDK_INT >= 28) {
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }
        return params;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Cfg.Init(this);
        // We are normally started with startForegroundService(), which obliges us to call
        // startForeground() within a few seconds no matter what happens next.
        Ntf.show(this, true);

        // intent is null when the system restarts a sticky service after killing its process.
        String action = intent != null ? intent.getAction() : null;

        if (Intent.ACTION_DELETE.equals(action) ||
                (intentProcessed && Intent.ACTION_INSERT.equals(action))) {
            Log.d(LOG, "Service got shutdown intent"); //NON-NLS
            Ntf.show(this, false);
            intentProcessed = true;
            Cfg.WasEnabled = false;
            Cfg.Save(this);
            if (!Cfg.PersistentNotification) {
                stopSelf();
                return START_NOT_STICKY;
            } else {
                stopFilter();
                return START_STICKY;
            }
        }
        if (Cfg.PersistentNotification && Intent.ACTION_RUN.equals(action)) {
            startFilter();
            Cfg.WasEnabled = true;
            Cfg.Save(this);
        }

        intentProcessed = true;
        Log.d(LOG, "Service got intent " + action); //NON-NLS
        if (intent != null && running && intent.hasExtra(TaskerActivity.BUNDLE_PATTERN)) {
            Cfg.Pattern = intent.getIntExtra(TaskerActivity.BUNDLE_PATTERN, Cfg.Pattern);
            refreshPattern();
        }
        if (running && getString(R.string.intent_brighter).equals(action)) {
            if (Cfg.Pattern > 0 && Cfg.Pattern != Grids.PatternIdCustom) {
                Cfg.Pattern--;
            }
            Cfg.Save(this);
            refreshPattern();
        }
        if (running && getString(R.string.intent_darker).equals(action)) {
            if (Cfg.Pattern + 1 < Grids.Patterns.length && Cfg.Pattern + 1 != Grids.PatternIdCustom) {
                Cfg.Pattern++;
            }
            Cfg.Save(this);
            refreshPattern();
        }
        Ntf.show(this, true);
        return START_STICKY;
    }

    private void refreshPattern() {
        if (view != null) {
            updatePattern();
            view.setBackground(makeDrawable());
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        destroyed = true;
        stopFilter();
        handler.removeCallbacksAndMessages(null);

        if (lightSensor != null) {
            sensors.unregisterListener(this, lightSensor);
        }
        if (screenOffReceiver != null) {
            try {
                unregisterReceiver(screenOffReceiver);
            } catch (Exception e) {
                Log.d(LOG, "unregisterReceiver failed: " + e); //NON-NLS
            }
        }
        Ntf.show(this, false);

        Log.d(LOG, "Service stopped"); //NON-NLS
        running = false;
        if (current == this) {
            current = null;
        }

        MainActivity guiCopy = gui;
        if (guiCopy != null)
            guiCopy.updateCheckbox();
        refreshTile();
    }

    int getShift() {
        long shift = (System.currentTimeMillis() / Grids.ShiftTimeouts[Cfg.ShiftTimeoutIdx]) % Grids.GridSize;
        return Grids.GridShift[(int)shift];
    }

    void updatePattern() {
        int shift = getShift();
        int shiftX = shift % Grids.GridSideSize;
        int shiftY = shift / Grids.GridSideSize;
        for (int i = 0; i < Grids.GridSize; i++) {
            int x = (i + shiftX) % Grids.GridSideSize;
            int y = ((i / Grids.GridSideSize) + shiftY) % Grids.GridSideSize;
            int color = (Grids.Patterns[Cfg.Pattern][i] == 0) ? Color.TRANSPARENT : Color.BLACK;
            bmp.setPixel(x, y, color);
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.values[0] > Cfg.LightSensorValue) {
            stopFilter();
        }
        if (event.values[0] < Cfg.LightSensorValue * 0.6f) {
            startFilter();
        }
    }

    class ScreenOffReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (lightSensor != null) {
                if (intent.getAction().equals(Intent.ACTION_SCREEN_OFF)) {
                    sensors.unregisterListener(FilterService.this, lightSensor);
                } else if (intent.getAction().equals(Intent.ACTION_SCREEN_ON)) {
                    StartSensor.get().registerListener(sensors, FilterService.this, lightSensor, 1200000, 1000000);
                }
            }
        }
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        Log.d(LOG, "Screen orientation changed, updating window layout"); //NON-NLS
        // view is null while the filter is off (e.g. light sensor says "bright") - the old code crashed here.
        if (view != null && windowManager != null) {
            try {
                windowManager.updateViewLayout(view, getLayoutParams());
            } catch (Exception e) {
                Log.d(LOG, "updateViewLayout failed: " + e); //NON-NLS
            }
        }
    }
}
