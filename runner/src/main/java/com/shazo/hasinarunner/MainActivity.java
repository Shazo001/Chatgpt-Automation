package com.shazo.hasinarunner;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.opengl.GLSurfaceView;

public class MainActivity extends Activity {
    private GLSurfaceView surface;
    private GameRenderer renderer;
    private HudOverlay hud;
    private float downX, downY;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        hideSystemBars();

        FrameLayout root = new FrameLayout(this);
        surface = new GLSurfaceView(this);
        surface.setEGLContextClientVersion(2);
        renderer = new GameRenderer(this);
        surface.setRenderer(renderer);
        surface.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        root.addView(surface, new FrameLayout.LayoutParams(-1, -1));

        hud = new HudOverlay();
        root.addView(hud, new FrameLayout.LayoutParams(-1, -1));
        root.setOnTouchListener((view, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                downX = event.getX();
                downY = event.getY();
                return true;
            }
            if (event.getAction() == MotionEvent.ACTION_UP) {
                float dx = event.getX() - downX;
                float dy = event.getY() - downY;
                if (Math.abs(dx) > 42 || Math.abs(dy) > 42) {
                    if (Math.abs(dx) > Math.abs(dy)) {
                        if (dx < 0) renderer.moveLeft(); else renderer.moveRight();
                    } else {
                        if (dy < 0) renderer.jump(); else renderer.slide();
                    }
                } else {
                    renderer.tap();
                }
                hud.invalidate();
                return true;
            }
            return true;
        });
        setContentView(root);
        hud.post(new Runnable() {
            @Override public void run() {
                if (!isFinishing()) {
                    hud.invalidate();
                    hud.postDelayed(this, 45);
                }
            }
        });
    }

    private void hideSystemBars() {
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            | View.SYSTEM_UI_FLAG_FULLSCREEN
            | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        );
    }

    @Override protected void onResume() {
        super.onResume();
        if (surface != null) surface.onResume();
        hideSystemBars();
    }

    @Override protected void onPause() {
        if (surface != null) surface.onPause();
        super.onPause();
    }

    private class HudOverlay extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF box = new RectF();

        HudOverlay() { super(MainActivity.this); setLayerType(View.LAYER_TYPE_SOFTWARE, null); }

        private void text(Canvas c, String value, float x, float y, float size, int color, boolean bold, Paint.Align align) {
            p.setColor(color);
            p.setTextSize(size);
            p.setTypeface(bold ? android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.BOLD)
                               : android.graphics.Typeface.create("sans-serif", android.graphics.Typeface.NORMAL));
            p.setTextAlign(align);
            p.setStyle(Paint.Style.FILL);
            c.drawText(value, x, y, p);
        }

        private void panel(Canvas c, float l, float t, float r, float b, int color, float radius) {
            p.setColor(color); p.setStyle(Paint.Style.FILL);
            c.drawRoundRect(new RectF(l,t,r,b), radius, radius, p);
        }

        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w = getWidth(), h = getHeight();
            int state = renderer.getState();
            if (state == GameRenderer.RUNNING) {
                panel(c, 20, 24, 198, 92, 0xcc101820, 18);
                text(c, "DISTANCE", 36, 51, 11, 0xff9eb7c5, true, Paint.Align.LEFT);
                text(c, String.valueOf(renderer.getScore()), 36, 79, 25, Color.WHITE, true, Paint.Align.LEFT);
                panel(c, w-142, 24, w-20, 92, 0xcc101820, 18);
                text(c, "COINS", w-126, 51, 11, 0xffffd36a, true, Paint.Align.LEFT);
                text(c, "◆ " + renderer.getCoins(), w-126, 79, 24, 0xffffd36a, true, Paint.Align.LEFT);
                text(c, "SWIPE  ←  →  MOVE     ↑  JUMP     ↓  SLIDE", w/2, h-28, 11, 0xeef5f5f5, true, Paint.Align.CENTER);
            } else {
                panel(c, 22, 22, w-22, h-22, 0x99071118, 28);
                text(c, "DHAKA METRO DASH", w/2, h*0.22f, 13, 0xff77e4c5, true, Paint.Align.CENTER);
                text(c, "HASINA RUN!", w/2, h*0.34f, 43, Color.WHITE, true, Paint.Align.CENTER);
                text(c, state == GameRenderer.READY ? "THE ENDLESS ESCAPE" : "RUN ENDED", w/2, h*0.40f, 15, 0xffffbd61, true, Paint.Align.CENTER);
                if (state == GameRenderer.OVER) {
                    text(c, "DISTANCE  " + renderer.getScore(), w/2, h*0.49f, 21, Color.WHITE, true, Paint.Align.CENTER);
                    text(c, "COINS  " + renderer.getCoins(), w/2, h*0.54f, 17, 0xffffd36a, true, Paint.Align.CENTER);
                } else {
                    text(c, "Dodge trains. Grab coins. Avoid the barriers.", w/2, h*0.49f, 14, 0xffd6e0e4, false, Paint.Align.CENTER);
                }
                panel(c, w*0.22f, h*0.61f, w*0.78f, h*0.69f, 0xff11a77d, 24);
                text(c, state == GameRenderer.READY ? "TAP TO START" : "TAP TO RUN AGAIN", w/2, h*0.655f, 18, Color.WHITE, true, Paint.Align.CENTER);
                text(c, "SWIPE LEFT / RIGHT TO CHANGE LANES", w/2, h*0.77f, 12, 0xffd4e0e3, true, Paint.Align.CENTER);
                text(c, "SWIPE UP TO JUMP  •  DOWN TO SLIDE", w/2, h*0.81f, 12, 0xffd4e0e3, true, Paint.Align.CENTER);
                text(c, "A tiny satirical endless runner", w/2, h*0.91f, 11, 0xff89a0aa, false, Paint.Align.CENTER);
            }
        }
    }
}
