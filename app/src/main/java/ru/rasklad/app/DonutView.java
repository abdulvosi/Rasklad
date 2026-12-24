package ru.rasklad.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

import java.util.Collections;
import java.util.Map;

/** Кольцо: каждой категории своя дуга. */
public final class DonutView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF bounds = new RectF();
    private float shown = 1;
    private Map<Category, Long> totals = Collections.emptyMap();

    public DonutView(Context context, AttributeSet attrs) {
        super(context, attrs);
        paint.setStyle(Paint.Style.STROKE);
    }

    void setTotals(Map<Category, Long> totals) {
        if (totals.equals(this.totals)) return;
        this.totals = totals;
        ValueAnimator animator = ValueAnimator.ofFloat(0, 1).setDuration(600);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(value -> {
            shown = (float) value.getAnimatedValue();
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float width = Math.min(getWidth(), getHeight()) * 0.12f;
        paint.setStrokeWidth(width);
        bounds.set(width / 2, width / 2, getWidth() - width / 2, getHeight() - width / 2);
        long sum = 0;
        for (long value : totals.values()) sum += value;
        if (sum == 0) {
            paint.setColor(getContext().getColor(R.color.hero_line));
            canvas.drawOval(bounds, paint);
            return;
        }
        float gap = totals.size() > 1 ? 2.5f : 0;
        float start = -90;
        for (Map.Entry<Category, Long> entry : totals.entrySet()) {
            float sweep = 360f * shown * entry.getValue() / sum;
            paint.setColor(entry.getKey().color);
            canvas.drawArc(bounds, start + gap / 2, Math.max(sweep - gap, 1), false, paint);
            start += sweep;
        }
    }
}
