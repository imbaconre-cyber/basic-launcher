package com.imbaconre.basiclauncher;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.animation.DecelerateInterpolator;

/**
 * Hand-written horizontal pager. Pages slide with the finger, rubber-band at the
 * ends and settle with a decelerating snap animation.
 */
public class Pager extends ViewGroup {

    public interface Listener {
        void onPageSelected(int index);

        void onScrollPosition(int index, float offset);
    }

    private final int touchSlop;
    private final int minFling;
    private final int maxFling;
    private VelocityTracker velocityTracker;
    private ValueAnimator settleAnimator;

    private int currentPage = 0;
    private float downX;
    private float downY;
    private float lastX;
    private boolean dragging = false;
    private boolean pagingEnabled = true;
    private Listener listener;

    private int lastDispatchIndex = -1;
    private float lastDispatchOffset = -1f;

    public Pager(Context context) {
        super(context);
        ViewConfiguration vc = ViewConfiguration.get(context);
        touchSlop = vc.getScaledTouchSlop();
        minFling = vc.getScaledMinimumFlingVelocity();
        maxFling = vc.getScaledMaximumFlingVelocity();
        setClipToPadding(false);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setPagingEnabled(boolean enabled) {
        pagingEnabled = enabled;
    }

    public int getCurrentPage() {
        return currentPage;
    }

    @Override
    protected LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        setMeasuredDimension(width, height);
        int childWidthSpec = MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY);
        int childHeightSpec = MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY);
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).measure(childWidthSpec, childHeightSpec);
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int width = r - l;
        int height = b - t;
        int count = getChildCount();
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            child.layout(i * width, 0, (i + 1) * width, height);
        }
        if (count > 0) {
            currentPage = Math.max(0, Math.min(currentPage, count - 1));
            int targetX = currentPage * width;
            if (getScrollX() != targetX) {
                scrollTo(targetX, 0);
            }
        }
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        int count = getChildCount();
        if (!pagingEnabled || count < 2) {
            return false;
        }
        int action = ev.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                downX = ev.getX();
                downY = ev.getY();
                lastX = downX;
                dragging = false;
                if (settleAnimator != null) {
                    settleAnimator.cancel();
                    settleAnimator = null;
                }
                if (velocityTracker == null) {
                    velocityTracker = VelocityTracker.obtain();
                } else {
                    velocityTracker.clear();
                }
                velocityTracker.addMovement(ev);
                break;
            case MotionEvent.ACTION_MOVE:
                float x = ev.getX();
                float y = ev.getY();
                float dx = x - downX;
                float dy = y - downY;
                if (velocityTracker != null) {
                    velocityTracker.addMovement(ev);
                }
                if (!dragging && Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy) * 1.15f) {
                    dragging = true;
                    lastX = x;
                    ViewParent parent = getParent();
                    if (parent != null) {
                        parent.requestDisallowInterceptTouchEvent(true);
                    }
                }
                break;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                recycleVelocityTracker();
                break;
            default:
                break;
        }
        return dragging;
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        int count = getChildCount();
        if (!pagingEnabled || count < 2) {
            return false;
        }
        int action = ev.getActionMasked();
        if (velocityTracker == null) {
            velocityTracker = VelocityTracker.obtain();
        }
        velocityTracker.addMovement(ev);
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                downX = ev.getX();
                downY = ev.getY();
                lastX = downX;
                dragging = false;
                if (settleAnimator != null) {
                    settleAnimator.cancel();
                    settleAnimator = null;
                }
                return true;
            case MotionEvent.ACTION_MOVE:
                float x = ev.getX();
                if (!dragging) {
                    float dx = x - downX;
                    float dy = ev.getY() - downY;
                    if (Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy) * 1.15f) {
                        dragging = true;
                        lastX = x;
                    }
                }
                if (dragging) {
                    float delta = lastX - x;
                    lastX = x;
                    int width = Math.max(1, getWidth());
                    int maxScroll = (count - 1) * width;
                    int target = getScrollX() + Math.round(delta);
                    if (target < 0) {
                        target = Math.round(target * 0.35f);
                    } else if (target > maxScroll) {
                        target = maxScroll + Math.round((target - maxScroll) * 0.35f);
                    }
                    scrollTo(target, 0);
                    dispatchScrollPosition();
                }
                return true;
            case MotionEvent.ACTION_UP:
                if (dragging) {
                    dragging = false;
                    velocityTracker.computeCurrentVelocity(1000, maxFling);
                    float xVel = velocityTracker.getXVelocity();
                    int width = Math.max(1, getWidth());
                    int maxPage = count - 1;
                    float scroll = getScrollX();
                    int target;
                    if (xVel < -minFling) {
                        target = (int) Math.floor(scroll / width) + 1;
                    } else if (xVel > minFling) {
                        target = (int) Math.ceil(scroll / width) - 1;
                    } else {
                        target = Math.round(scroll / width);
                    }
                    target = Math.max(0, Math.min(maxPage, target));
                    recycleVelocityTracker();
                    settleTo(target);
                } else {
                    recycleVelocityTracker();
                }
                return true;
            case MotionEvent.ACTION_CANCEL:
                if (dragging) {
                    dragging = false;
                    recycleVelocityTracker();
                    int width = Math.max(1, getWidth());
                    int target = Math.round(getScrollX() / (float) width);
                    target = Math.max(0, Math.min(count - 1, target));
                    settleTo(target);
                } else {
                    recycleVelocityTracker();
                }
                return true;
            default:
                return true;
        }
    }

    private void recycleVelocityTracker() {
        if (velocityTracker != null) {
            velocityTracker.recycle();
            velocityTracker = null;
        }
    }

    public void setCurrentItem(int index, boolean animate) {
        int count = getChildCount();
        if (count == 0) {
            return;
        }
        index = Math.max(0, Math.min(index, count - 1));
        if (settleAnimator != null) {
            settleAnimator.cancel();
            settleAnimator = null;
        }
        int width = getWidth();
        if (!animate || width == 0) {
            currentPage = index;
            if (width > 0) {
                scrollTo(index * width, 0);
            }
            if (listener != null) {
                listener.onPageSelected(index);
            }
            dispatchScrollPosition();
        } else {
            settleTo(index);
        }
    }

    private void settleTo(final int target) {
        int count = getChildCount();
        if (count == 0) {
            return;
        }
        final int clamped = Math.max(0, Math.min(target, count - 1));
        final int width = Math.max(1, getWidth());
        final int startX = getScrollX();
        final int endX = clamped * width;
        if (settleAnimator != null) {
            settleAnimator.cancel();
            settleAnimator = null;
        }
        if (startX == endX) {
            finishSettle(clamped);
            return;
        }
        float dist = Math.min(1.5f, Math.abs(endX - startX) / (float) width);
        long duration = (long) (200 + 130 * dist);
        settleAnimator = ValueAnimator.ofFloat(0f, 1f);
        settleAnimator.setDuration(duration);
        settleAnimator.setInterpolator(new DecelerateInterpolator(1.7f));
        settleAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                float f = (Float) animation.getAnimatedValue();
                scrollTo(Math.round(startX + (endX - startX) * f), 0);
                dispatchScrollPosition();
            }
        });
        settleAnimator.addListener(new AnimatorListenerAdapter() {
            private boolean canceled = false;

            @Override
            public void onAnimationCancel(Animator animation) {
                canceled = true;
            }

            @Override
            public void onAnimationEnd(Animator animation) {
                if (!canceled) {
                    settleAnimator = null;
                    finishSettle(clamped);
                }
            }
        });
        settleAnimator.start();
    }

    private void finishSettle(int target) {
        int count = getChildCount();
        if (count == 0) {
            return;
        }
        target = Math.max(0, Math.min(target, count - 1));
        int width = getWidth();
        scrollTo(target * width, 0);
        boolean changed = target != currentPage;
        currentPage = target;
        if (changed && listener != null) {
            listener.onPageSelected(target);
        }
        dispatchScrollPosition();
    }

    private void dispatchScrollPosition() {
        if (listener == null) {
            return;
        }
        int count = getChildCount();
        int width = getWidth();
        if (count == 0 || width == 0) {
            return;
        }
        float pos = getScrollX() / (float) width;
        if (pos < 0f) {
            pos = 0f;
        }
        int max = count - 1;
        if (pos > max) {
            pos = max;
        }
        int index = (int) Math.floor(pos);
        if (index >= count) {
            index = count - 1;
        }
        float offset = pos - index;
        if (index != lastDispatchIndex || Math.abs(offset - lastDispatchOffset) > 0.001f) {
            lastDispatchIndex = index;
            lastDispatchOffset = offset;
            listener.onScrollPosition(index, offset);
        }
    }
}
