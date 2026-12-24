package ru.rasklad.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

/** Столбики трат по дням месяца. Над самым высоким подписана сумма. */
public final class DaysView extends View {

    private final Paint bar = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private long[] days = new long[0];

    public DaysView(Context context, AttributeSet attrs) {
        super(context, attrs);
        text.setTextSize(12 * getResources().getDisplayMetrics().scaledDensity);
        text.setColor(context.getColor(R.color.on_surface_variant));
        text.setTextAlign(Paint.Align.CENTER);
    }

    /** days[0] соответствует первому числу. */
    void setDays(long[] days) {
        this.days = days;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (days.length == 0) return;
        int highest = 0;
        for (int i = 0; i < days.length; i++) if (days[i] > days[highest]) highest = i;
        if (days[highest] == 0) return;

        float step = (float) getWidth() / days.length;
        float line = text.getTextSize() * 1.5f;
        float bottom = getHeight() - line;
        float radius = step * 0.25f;
        for (int i = 0; i < days.length; i++) {
            float center = step * (i + 0.5f);
            float height = Math.max((bottom - line) * days[i] / days[highest], step * 0.15f);
            bar.setColor(getContext().getColor(days[i] == 0 ? R.color.outline : i == highest ? R.color.accent : R.color.primary));
            canvas.drawRoundRect(center - step * 0.35f, bottom - height, center + step * 0.35f, bottom,
                    radius, radius, bar);
            int number = i + 1;
            if (number == 1 || number % 5 == 0 && number < 31) {
                canvas.drawText(Integer.toString(number), center, getHeight() - text.descent(), text);
            }
        }
        String label = Money.format(days[highest]);
        float half = text.measureText(label) / 2;
        float x = Math.max(half, Math.min(getWidth() - half, step * (highest + 0.5f)));
        canvas.drawText(label, x, line * 0.7f, text);
    }
}
