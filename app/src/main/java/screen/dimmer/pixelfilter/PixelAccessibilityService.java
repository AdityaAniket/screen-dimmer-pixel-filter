package screen.dimmer.pixelfilter;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;

/**
 * Does nothing except exist. While it is enabled, FilterService can add its overlay as a
 * TYPE_ACCESSIBILITY_OVERLAY window, which Android draws above the status bar and navigation bar
 * and treats as trusted for touch pass-through (so no 80% opacity cap).
 */
public class PixelAccessibilityService extends AccessibilityService {
    static volatile PixelAccessibilityService instance = null;

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        instance = this;
        FilterService.accessibilityChanged();
    }

    @Override
    public boolean onUnbind(android.content.Intent intent) {
        instance = null;
        FilterService.accessibilityChanged();
        return super.onUnbind(intent);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
    }

    @Override
    public void onInterrupt() {
    }
}
