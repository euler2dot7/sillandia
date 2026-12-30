// SPDX-License-Identifier: GPL-3.0-or-later
package it.sillabe.sillandia.ui.widget;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

/**
 * Lays children out in rows, centred unless told otherwise, starting a new
 * row when one is full.
 * Children draw outside their boxes (shadows, bounces), so nothing is clipped.
 */
public final class FlowLayout extends ViewGroup {
    private final int spacing, runSpacing;
    private final boolean centred;

    public FlowLayout(Context context, float spacing, float runSpacing) {
        this(context, spacing, runSpacing, true);
    }

    /** @param centred false to start every row at the left edge, like text */
    public FlowLayout(Context context, float spacing, float runSpacing, boolean centred) {
        super(context);
        this.centred = centred;
        this.spacing = Math.round(spacing);
        this.runSpacing = Math.round(runSpacing);
        setClipChildren(false);
        setClipToPadding(false);
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int available = MeasureSpec.getMode(widthSpec) == MeasureSpec.UNSPECIFIED
                ? Integer.MAX_VALUE : MeasureSpec.getSize(widthSpec);
        int rowWidth = 0, rowHeight = 0, widest = 0, total = 0;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            child.measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED);
            int w = child.getMeasuredWidth(), h = child.getMeasuredHeight();
            if (rowWidth > 0 && rowWidth + spacing + w > available) {
                widest = Math.max(widest, rowWidth);
                total += rowHeight + runSpacing;
                rowWidth = 0;
                rowHeight = 0;
            }
            rowWidth += (rowWidth > 0 ? spacing : 0) + w;
            rowHeight = Math.max(rowHeight, h);
        }
        widest = Math.max(widest, rowWidth);
        total += rowHeight;
        int width = MeasureSpec.getMode(widthSpec) == MeasureSpec.EXACTLY ? available : Math.min(widest, available);
        setMeasuredDimension(width, total);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int available = r - l;
        int y = 0, start = 0;
        while (start < getChildCount()) {
            // Find the children of this row.
            int end = start, rowWidth = 0, rowHeight = 0;
            while (end < getChildCount()) {
                int w = getChildAt(end).getMeasuredWidth();
                if (end > start && rowWidth + spacing + w > available) break;
                rowWidth += (end > start ? spacing : 0) + w;
                rowHeight = Math.max(rowHeight, getChildAt(end).getMeasuredHeight());
                end++;
            }
            int x = centred ? (available - rowWidth) / 2 : 0;
            for (int i = start; i < end; i++) {
                View child = getChildAt(i);
                int top = y + (rowHeight - child.getMeasuredHeight()) / 2;
                child.layout(x, top, x + child.getMeasuredWidth(), top + child.getMeasuredHeight());
                x += child.getMeasuredWidth() + spacing;
            }
            y += rowHeight + runSpacing;
            start = end;
        }
    }
}
