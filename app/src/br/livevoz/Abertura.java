package br.livevoz;

import android.animation.*;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.*;
import android.view.animation.LinearInterpolator;

/** Tela de carregamento animada, por cima do app. */
public class Abertura extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Drawable logo;
    private final float d;
    private float t;

    public Abertura(Context c) {
        super(c);
        d = getResources().getDisplayMetrics().density;
        logo = c.getDrawable(R.mipmap.ic);
        setClickable(true);
        ValueAnimator a = ValueAnimator.ofFloat(0, 1);
        a.setDuration(2400);
        a.setInterpolator(new LinearInterpolator());
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            public void onAnimationUpdate(ValueAnimator v) {
                t = (Float) v.getAnimatedValue();
                invalidate();
            }
        });
        a.addListener(new AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(Animator x) {
                animate().alpha(0).setDuration(350).withEndAction(new Runnable() {
                    public void run() {
                        if (getParent() != null) ((ViewGroup) getParent()).removeView(Abertura.this);
                    }
                });
            }
        });
        a.start();
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), cx = w / 2, cy = getHeight() / 2 - 60 * d;
        c.drawColor(0xff0b0b18);

        p.setShader(new RadialGradient(cx, cy, 220 * d, 0x668b2cf5, 0x000b0b18, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, 220 * d, p);
        p.setShader(null);

        // logo entra crescendo, com um leve "quique"
        float e = Math.min(1, t * 2.5f) - 1;
        float escala = 1 + e * e * (2.7f * e + 1.7f);
        float r = 64 * d * Math.max(0, escala);
        Path circulo = new Path();
        circulo.addCircle(cx, cy, r, Path.Direction.CW);
        c.save();
        c.clipPath(circulo);
        logo.setBounds((int) (cx - r), (int) (cy - r), (int) (cx + r), (int) (cy + r));
        logo.draw(c);
        c.restore();

        p.setTextAlign(Paint.Align.CENTER);
        p.setTypeface(Typeface.create("sans-serif-black", Typeface.NORMAL));
        p.setColor(Color.WHITE);
        p.setTextSize(34 * d);
        c.drawText("Antônio Live", cx, cy + 122 * d, p);
        p.setTypeface(Typeface.DEFAULT);
        p.setColor(0xffa3a3c2);
        p.setTextSize(15 * d);
        c.drawText("Teu chat em voz alta", cx, cy + 148 * d, p);

        p.setColor(0xffff2e74);
        for (int i = 0; i < 9; i++) {
            float alt = (8 + 22 * (float) Math.abs(Math.sin(t * 14 + i * 0.7))) * d;
            float x = cx + (i - 4) * 12 * d, y = cy + 195 * d;
            c.drawRoundRect(x - 3 * d, y - alt / 2, x + 3 * d, y + alt / 2, 3 * d, 3 * d, p);
        }

        float larg = 180 * d, y = cy + 235 * d;
        p.setColor(0xff23233f);
        c.drawRoundRect(cx - larg / 2, y, cx + larg / 2, y + 5 * d, 3 * d, 3 * d, p);
        p.setColor(0xff14c8e8);
        c.drawRoundRect(cx - larg / 2, y, cx - larg / 2 + larg * t, y + 5 * d, 3 * d, 3 * d, p);
    }
}
