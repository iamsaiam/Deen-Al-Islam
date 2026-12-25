package com.aroet.deenalislam;

import android.app.Activity;
import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * Keeps feature headers behind the status bar while keeping their content
 * below it. This is shared by the menu pages so every screen has one
 * consistent edge-to-edge treatment.
 */
public final class EdgeToEdgeHelper {

    private EdgeToEdgeHelper() {
    }

    public static void apply(Activity activity, View root, View header, boolean darkHeader) {
        apply(activity, root, header, darkHeader, true);
    }

    public static void apply(Activity activity, View root, View header, boolean darkHeader,
                             boolean includeBottomInset) {
        if (activity == null || root == null || header == null) return;

        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(activity.getWindow(), activity.getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(!darkHeader);

        final int rootLeft = root.getPaddingLeft();
        final int rootTop = root.getPaddingTop();
        final int rootRight = root.getPaddingRight();
        final int headerLeft = header.getPaddingLeft();
        final int headerTop = header.getPaddingTop();
        final int headerRight = header.getPaddingRight();
        final int headerBottom = header.getPaddingBottom();

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());

            // The header background draws under the status bar; only its
            // inner content is pushed down by the inset.
            header.setPadding(
                    headerLeft,
                    headerTop + systemBars.top,
                    headerRight,
                    headerBottom
            );

            // Keep bottom content clear of gesture/navigation insets, but do
            // not push the header down as the old root-padding approach did.
            v.setPadding(rootLeft, rootTop, rootRight, includeBottomInset ? systemBars.bottom : root.getPaddingBottom());
            return insets;
        });

        ViewCompat.requestApplyInsets(root);
    }
}
