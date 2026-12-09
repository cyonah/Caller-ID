package zorro.dimyon.calleridentity.helpers;

import android.annotation.SuppressLint;
import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.widget.RelativeLayout;

public class SwipeDismissLayout extends RelativeLayout {
    private float startX = 0f;
    private float dX = 0f;
    private OnDismissListener dismissListener;

    public interface OnDismissListener {
        void onDismiss();
    }

    public SwipeDismissLayout(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    public void setOnDismissListener(OnDismissListener listener) {
        this.dismissListener = listener;
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    public boolean onTouchEvent(MotionEvent event) {
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                startX = event.getRawX();
                dX = 0f; // reset, otherwise a stale value from the last gesture dismisses on a tap
                return true;
            case MotionEvent.ACTION_MOVE:
                dX = event.getRawX() - startX;
                setTranslationX(dX);
                setAlpha(1f - Math.min(1f, Math.abs(dX) / Math.max(1f, getWidth())));
                return true;
            case MotionEvent.ACTION_UP:
                if (Math.abs(dX) > (float) getWidth() / 4 && dismissListener != null) {
                    dismissListener.onDismiss();
                } else {
                    animate().translationX(0f).alpha(1f).setDuration(100).start();
                }
                dX = 0f;
                return true;
            case MotionEvent.ACTION_CANCEL:
                animate().translationX(0f).alpha(1f).setDuration(100).start();
                dX = 0f;
                return true;
            default:
                return true;
        }
    }
}
