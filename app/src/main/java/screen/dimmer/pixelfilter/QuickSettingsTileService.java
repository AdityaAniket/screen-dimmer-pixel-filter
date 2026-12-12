package screen.dimmer.pixelfilter;

import android.app.PendingIntent;
import android.content.Intent;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public class QuickSettingsTileService extends TileService {

    @Override
    @SuppressWarnings("deprecation")
    public void onClick() {
        // MainActivity is a see-through "trampoline" that toggles the filter and closes itself.
        // Starting activities from a tile must go through startActivityAndCollapse().
        Intent activityIntent = new Intent(this, MainActivity.class);
        activityIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, activityIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));
        } else {
            startActivityAndCollapse(activityIntent);
        }
    }

    @Override
    public void onStartListening() {
        updateTileState(FilterService.running ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
    }

    private void updateTileState(final int state) {
        final Tile tile = getQsTile();
        if (tile == null)
            return;
        tile.setState(state);
        tile.updateTile();
    }
}
