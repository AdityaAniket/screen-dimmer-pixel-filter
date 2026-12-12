package screen.dimmer.pixelfilter;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.drawable.Icon;
import android.os.Build;

public class Ntf {
    public static final String LOG = "Pixel Filter"; //NON-NLS
    public static final int NTF_ID = 3321;
    // A channel's importance cannot be changed by the app after creation, so use two channels.
    private static final String CHANNEL_LOW = "pixelfilter_low"; //NON-NLS
    private static final String CHANNEL_MIN = "pixelfilter_min"; //NON-NLS

    private static void ensureChannels(Service ctx, NotificationManager mgr) {
        mgr.createNotificationChannel(new NotificationChannel(CHANNEL_LOW,
                ctx.getString(R.string.notif_channel_low), NotificationManager.IMPORTANCE_LOW));
        mgr.createNotificationChannel(new NotificationChannel(CHANNEL_MIN,
                ctx.getString(R.string.notif_channel_min), NotificationManager.IMPORTANCE_MIN));
    }

    private static PendingIntent svc(Service ctx, String action) {
        Intent i = new Intent(action, null, ctx, FilterService.class);
        return PendingIntent.getForegroundService(ctx, 0, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    /** Shows the notification as the service's foreground notification, or removes it. */
    public static void show(Service ctx, boolean enable) {
        NotificationManager ntfMgr = (NotificationManager) ctx.getSystemService(Service.NOTIFICATION_SERVICE);

        if (enable || Cfg.PersistentNotification) {
            ensureChannels(ctx, ntfMgr);

            PendingIntent edit = PendingIntent.getActivity(ctx, 0,
                    new Intent(Intent.ACTION_EDIT, null, ctx, MainActivity.class),
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
            PendingIntent cancel = svc(ctx, enable ? Intent.ACTION_DELETE : Intent.ACTION_RUN);
            PendingIntent increase = svc(ctx, ctx.getString(R.string.intent_darker));
            PendingIntent decrease = svc(ctx, ctx.getString(R.string.intent_brighter));

            Notification.Action actConfigure = new Notification.Action.Builder(
                    Icon.createWithResource(ctx, R.drawable.ic_build), ctx.getString(R.string.configure), edit).build();
            Notification.Action actDarker = new Notification.Action.Builder(
                    Icon.createWithResource(ctx, R.drawable.ic_add_circle_outline), ctx.getString(R.string.darker), increase).build();
            Notification.Action actBrighter = new Notification.Action.Builder(
                    Icon.createWithResource(ctx, R.drawable.ic_remove_circle_outline), ctx.getString(R.string.brighter), decrease).build();

            Notification ntf = new Notification.Builder(ctx, Cfg.HideNotification ? CHANNEL_MIN : CHANNEL_LOW)
                    .setContentTitle(ctx.getString(R.string.app_name) +
                            (enable ? " - " + Grids.PatternNames[Cfg.Pattern] : ""))
                    .setContentText(enable ? ctx.getString(R.string.tap_to_disable) : ctx.getString(R.string.enable_filter_checkbox))
                    .setContentIntent(cancel)
                    .addAction(actConfigure)
                    .addAction(actDarker)
                    .addAction(actBrighter)
                    .setDeleteIntent(cancel)
                    .setSmallIcon(R.drawable.notification)
                    .setOngoing(true)
                    .setLocalOnly(true)
                    .setVisibility(Notification.VISIBILITY_PUBLIC)
                    .setShowWhen(false)
                    .build();

            if (Build.VERSION.SDK_INT >= 34) {
                ctx.startForeground(NTF_ID, ntf, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
            } else {
                ctx.startForeground(NTF_ID, ntf);
            }
        } else {
            ctx.stopForeground(Service.STOP_FOREGROUND_REMOVE);
            ntfMgr.cancel(NTF_ID);
        }
    }
}
