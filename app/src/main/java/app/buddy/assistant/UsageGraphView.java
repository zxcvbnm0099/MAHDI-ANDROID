package app.buddy.assistant;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/**
 * Compact real-time sparkline chart view for CPU and RAM percentages (0..100).
 * Draws subtle grid lines, filled area under the curve, and crisp stroke.
 */
final class UsageGraphView extends View {
    private final Paint gridPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path linePath = new Path();
    private final Path fillPath = new Path();
    private float[] values = new float[0];
    private int strokeColor = Ui.ACCENT;

    UsageGraphView(Context context, int color) {
        super(context);
        strokeColor = color;
        gridPaint.setStyle(Paint.Style.STROKE);
        gridPaint.setStrokeWidth(Ui.dp(context, 1));
        gridPaint.setColor(Ui.LINE);
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(Ui.dp(context, 2));
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);
        linePaint.setColor(color);
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(Theme.withAlpha(color, 0x33));
    }

    void setSamples(float[] samples, int color) {
        this.values = samples == null ? new float[0] : samples;
        this.strokeColor = color;
        linePaint.setColor(color);
        fillPaint.setColor(Theme.withAlpha(color, 0x33));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        if (w <= 4 || h <= 4) return;

        float pad = Ui.dp(getContext(), 2);
        float gw = w - pad * 2f;
        float gh = h - pad * 2f;

        // Horizontal 25%, 50%, 75% reference lines
        for (int i = 1; i <= 3; i++) {
            float y = pad + gh * (i / 4f);
            canvas.drawLine(pad, y, w - pad, y, gridPaint);
        }

        if (values.length < 2) {
            float pct = values.length == 1 ? values[0] : 0f;
            float y = pad + gh * (1f - Math.max(0f, Math.min(100f, pct)) / 100f);
            canvas.drawLine(pad, y, w - pad, y, linePaint);
            return;
        }

        linePath.reset();
        fillPath.reset();
        float stepX = gw / (SystemStats.HISTORY_SIZE - 1);
        float startX = w - pad - stepX * (values.length - 1);
        for (int i = 0; i < values.length; i++) {
            float x = startX + i * stepX;
            float pct = Math.max(0f, Math.min(100f, values[i]));
            float y = pad + gh * (1f - pct / 100f);
            if (i == 0) {
                linePath.moveTo(x, y);
                fillPath.moveTo(x, h - pad);
                fillPath.lineTo(x, y);
            } else {
                linePath.lineTo(x, y);
                fillPath.lineTo(x, y);
            }
        }
        fillPath.lineTo(w - pad, h - pad);
        fillPath.close();
        canvas.drawPath(fillPath, fillPaint);
        canvas.drawPath(linePath, linePaint);
    }

    int color() {
        return strokeColor;
    }
}
