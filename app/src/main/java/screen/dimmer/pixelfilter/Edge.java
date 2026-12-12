package screen.dimmer.pixelfilter;

import android.app.Activity;
import android.view.View;
import android.view.WindowInsets;

/**
 * Android 15+ forces edge-to-edge for apps targeting API 35+, so activity content
 * would otherwise be drawn under the status bar, camera cut-out and gesture bar.
 */
public final class Edge {
    private Edge() {}

    @SuppressWarnings("deprecation")
    public static void pad(Activity activity) {
        final View content = activity.findViewById(android.R.id.content);
        if (content == null) {
            return;
        }
        content.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                        insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
                return insets;
            }
        });
        content.requestApplyInsets();
    }
}
