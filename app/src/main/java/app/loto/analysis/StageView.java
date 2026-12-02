package app.loto.analysis;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

/**
 * The room behind the screen, as in Nova: black, all over. (Until 2.00 a hazy stage lit in amber, with a lighting rig
 * and film grain; Nova's cards read by their edges on pure black instead.)
 */
final class StageView extends View {
    StageView(Context c) {
        super(c);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        canvas.drawColor(Theme.BG);
    }
}
