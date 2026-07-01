package cz.postpepek.padajicimazlicci;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public class CritterGameView extends View {
    private static final int MAX_CRITTERS = 20;
    private static final int[] BODY_COLORS = {
            Color.rgb(255, 202, 58),
            Color.rgb(255, 89, 94),
            Color.rgb(138, 201, 38),
            Color.rgb(25, 130, 196),
            Color.rgb(106, 76, 147),
            Color.rgb(255, 146, 76),
            Color.rgb(78, 205, 196),
            Color.rgb(247, 111, 142)
    };

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random random = new Random();
    private final List<Critter> critters = new ArrayList<>();
    private final List<Spark> sparks = new ArrayList<>();
    private final RectF rect = new RectF();
    private final Path path = new Path();
    private final AnimalSoundPlayer soundPlayer = new AnimalSoundPlayer();

    private long lastFrameTime;
    private long lastSpawnTime;
    private long startedAt;
    private int score;
    private Shader backgroundShader;

    public CritterGameView(Context context) {
        super(context);
        setFocusable(true);
        textPaint.setColor(Color.WHITE);
        textPaint.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        startedAt = SystemClock.elapsedRealtime();
    }

    @Override
    protected void onSizeChanged(int width, int height, int oldWidth, int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        backgroundShader = new LinearGradient(
                0, 0, width, height,
                new int[] {
                        Color.rgb(46, 196, 255),
                        Color.rgb(154, 224, 106),
                        Color.rgb(255, 212, 93)
                },
                new float[] {0f, 0.58f, 1f},
                Shader.TileMode.CLAMP);

        critters.clear();
        for (int i = 0; i < Math.min(14, MAX_CRITTERS); i++) {
            Critter critter = createCritter();
            critter.y = -dp(50) - random.nextInt(Math.max(1, height));
            critters.add(critter);
        }
        lastFrameTime = SystemClock.elapsedRealtime();
        lastSpawnTime = lastFrameTime;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        long now = SystemClock.elapsedRealtime();
        float dt = Math.min(0.04f, Math.max(0.001f, (now - lastFrameTime) / 1000f));
        lastFrameTime = now;

        update(dt, now);
        drawBackground(canvas, now);
        drawCritters(canvas);
        drawSparks(canvas);
        drawHud(canvas);
        drawHint(canvas, now);

        postInvalidateOnAnimation();
    }

    private void update(float dt, long now) {
        for (Critter critter : critters) {
            critter.y += critter.speed * dt;
            critter.phase += critter.wobbleSpeed * dt;
            critter.x += Math.sin(critter.phase) * critter.drift * dt;

            float margin = critter.size * 0.75f;
            if (critter.x < margin) {
                critter.x = margin;
            } else if (critter.x > getWidth() - margin) {
                critter.x = getWidth() - margin;
            }
        }

        Iterator<Critter> critterIterator = critters.iterator();
        while (critterIterator.hasNext()) {
            Critter critter = critterIterator.next();
            if (critter.y - critter.size > getHeight() + dp(40)) {
                critterIterator.remove();
            }
        }

        if (now - lastSpawnTime > 260 && critters.size() < MAX_CRITTERS) {
            critters.add(createCritter());
            lastSpawnTime = now;
        }

        Iterator<Spark> sparkIterator = sparks.iterator();
        while (sparkIterator.hasNext()) {
            Spark spark = sparkIterator.next();
            spark.life -= dt;
            if (spark.life <= 0) {
                sparkIterator.remove();
                continue;
            }
            spark.x += spark.vx * dt;
            spark.y += spark.vy * dt;
            spark.vy += dp(220) * dt;
            spark.rotation += spark.spin * dt;
        }
    }

    private void drawBackground(Canvas canvas, long now) {
        paint.setShader(backgroundShader);
        paint.setStyle(Paint.Style.FILL);
        canvas.drawRect(0, 0, getWidth(), getHeight(), paint);
        paint.setShader(null);

        paint.setColor(Color.argb(70, 255, 255, 255));
        float wave = (now % 9000L) / 9000f * getWidth();
        for (int i = 0; i < 9; i++) {
            float x = (i * dp(76) + wave) % (getWidth() + dp(90)) - dp(45);
            float y = getHeight() * (0.12f + (i % 5) * 0.15f);
            canvas.drawCircle(x, y, dp(9 + (i % 3) * 5), paint);
        }
    }

    private void drawCritters(Canvas canvas) {
        for (Critter critter : critters) {
            drawCritter(canvas, critter);
        }
    }

    private void drawCritter(Canvas canvas, Critter critter) {
        float bob = (float) Math.sin(critter.phase * 1.7f) * critter.size * 0.05f;
        float x = critter.x;
        float y = critter.y + bob;
        float s = critter.size;

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(darken(critter.color, 0.18f));
        path.reset();
        path.moveTo(x, y - s * 0.82f);
        path.cubicTo(x + s * 0.72f, y - s * 0.78f, x + s * 0.95f, y - s * 0.05f, x + s * 0.69f, y + s * 0.47f);
        path.cubicTo(x + s * 0.46f, y + s * 0.96f, x - s * 0.46f, y + s * 0.96f, x - s * 0.69f, y + s * 0.47f);
        path.cubicTo(x - s * 0.95f, y - s * 0.05f, x - s * 0.72f, y - s * 0.78f, x, y - s * 0.82f);
        path.close();
        canvas.drawPath(path, paint);

        paint.setColor(critter.color);
        path.offset(0, -s * 0.04f);
        canvas.drawPath(path, paint);
        path.offset(0, s * 0.04f);

        paint.setColor(withAlpha(Color.WHITE, 95));
        rect.set(x - s * 0.45f, y - s * 0.58f, x - s * 0.03f, y - s * 0.15f);
        canvas.drawOval(rect, paint);

        drawFace(canvas, critter, x, y, s);
        drawFeet(canvas, critter, x, y, s);
    }

    private void drawFace(Canvas canvas, Critter critter, float x, float y, float s) {
        paint.setColor(Color.WHITE);
        canvas.drawCircle(x - s * 0.25f, y - s * 0.18f, s * 0.16f, paint);
        canvas.drawCircle(x + s * 0.25f, y - s * 0.18f, s * 0.16f, paint);

        paint.setColor(Color.rgb(32, 31, 35));
        float look = (float) Math.sin(critter.phase) * s * 0.035f;
        canvas.drawCircle(x - s * 0.25f + look, y - s * 0.16f, s * 0.07f, paint);
        canvas.drawCircle(x + s * 0.25f + look, y - s * 0.16f, s * 0.07f, paint);

        strokePaint.setColor(Color.rgb(75, 52, 45));
        strokePaint.setStrokeWidth(Math.max(dp(2), s * 0.055f));
        path.reset();
        if (critter.mood == 0) {
            path.moveTo(x - s * 0.22f, y + s * 0.16f);
            path.quadTo(x, y + s * 0.31f, x + s * 0.22f, y + s * 0.16f);
        } else if (critter.mood == 1) {
            path.moveTo(x - s * 0.18f, y + s * 0.20f);
            path.lineTo(x + s * 0.18f, y + s * 0.20f);
        } else {
            rect.set(x - s * 0.16f, y + s * 0.08f, x + s * 0.16f, y + s * 0.34f);
            canvas.drawOval(rect, strokePaint);
            return;
        }
        canvas.drawPath(path, strokePaint);
    }

    private void drawFeet(Canvas canvas, Critter critter, float x, float y, float s) {
        paint.setColor(darken(critter.color, 0.25f));
        float wiggle = (float) Math.sin(critter.phase * 2f) * s * 0.04f;
        rect.set(x - s * 0.45f, y + s * 0.62f + wiggle, x - s * 0.12f, y + s * 0.84f + wiggle);
        canvas.drawOval(rect, paint);
        rect.set(x + s * 0.12f, y + s * 0.62f - wiggle, x + s * 0.45f, y + s * 0.84f - wiggle);
        canvas.drawOval(rect, paint);
    }

    private void drawSparks(Canvas canvas) {
        for (Spark spark : sparks) {
            float alpha = Math.max(0f, Math.min(1f, spark.life / spark.maxLife));
            paint.setColor(withAlpha(spark.color, (int) (255 * alpha)));
            canvas.save();
            canvas.rotate(spark.rotation, spark.x, spark.y);
            if (spark.star) {
                drawStar(canvas, spark.x, spark.y, spark.size);
            } else {
                canvas.drawCircle(spark.x, spark.y, spark.size, paint);
            }
            canvas.restore();
        }
    }

    private void drawStar(Canvas canvas, float x, float y, float r) {
        path.reset();
        for (int i = 0; i < 10; i++) {
            double angle = -Math.PI / 2 + i * Math.PI / 5;
            float radius = i % 2 == 0 ? r : r * 0.46f;
            float px = x + (float) Math.cos(angle) * radius;
            float py = y + (float) Math.sin(angle) * radius;
            if (i == 0) {
                path.moveTo(px, py);
            } else {
                path.lineTo(px, py);
            }
        }
        path.close();
        canvas.drawPath(path, paint);
    }

    private void drawHud(Canvas canvas) {
        float left = dp(14);
        float top = dp(14);
        float width = dp(128);
        float height = dp(44);
        paint.setColor(Color.argb(145, 32, 47, 67));
        canvas.drawRoundRect(left, top, left + width, top + height, dp(16), dp(16), paint);

        textPaint.setTextAlign(Paint.Align.LEFT);
        textPaint.setTextSize(dp(17));
        canvas.drawText("Body: " + score, left + dp(14), top + dp(29), textPaint);
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    private void drawHint(Canvas canvas, long now) {
        long elapsed = now - startedAt;
        if (elapsed > 5400) {
            return;
        }
        float alpha = elapsed < 3600 ? 1f : Math.max(0f, 1f - (elapsed - 3600) / 1800f);
        float cx = getWidth() / 2f;
        float cy = getHeight() * 0.56f;
        float width = Math.min(getWidth() - dp(36), dp(330));
        paint.setColor(Color.argb((int) (155 * alpha), 26, 41, 61));
        canvas.drawRoundRect(cx - width / 2, cy - dp(44), cx + width / 2, cy + dp(44), dp(18), dp(18), paint);

        textPaint.setColor(Color.argb((int) (255 * alpha), 255, 255, 255));
        textPaint.setTextSize(dp(23));
        canvas.drawText("Ťukni na mazlíčka", cx, cy - dp(5), textPaint);
        textPaint.setTextSize(dp(15));
        canvas.drawText("každý má jiný zvuk", cx, cy + dp(24), textPaint);
        textPaint.setColor(Color.WHITE);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action != MotionEvent.ACTION_DOWN && action != MotionEvent.ACTION_POINTER_DOWN) {
            return true;
        }

        int pointerIndex = event.getActionIndex();
        float touchX = event.getX(pointerIndex);
        float touchY = event.getY(pointerIndex);
        playAnimalSound();
        for (int i = critters.size() - 1; i >= 0; i--) {
            Critter critter = critters.get(i);
            float dx = (touchX - critter.x) / (critter.size * 1.18f);
            float dy = (touchY - critter.y) / (critter.size * 1.28f);
            if (dx * dx + dy * dy <= 1.0f) {
                critters.remove(i);
                touchCritter(critter);
                return true;
            }
        }
        return true;
    }

    private void touchCritter(Critter critter) {
        score++;
        addSparks(critter);

        while (critters.size() < Math.min(MAX_CRITTERS, 15 + score / 5)) {
            critters.add(createCritter());
        }
    }

    private void playAnimalSound() {
        soundPlayer.playRandom();
    }

    @Override
    public boolean performClick() {
        super.performClick();
        return true;
    }

    private void addSparks(Critter critter) {
        int count = 18 + random.nextInt(12);
        for (int i = 0; i < count; i++) {
            double angle = TWO_PI() * i / count + random.nextFloat() * 0.38f;
            float speed = dp(80 + random.nextInt(190));
            Spark spark = new Spark();
            spark.x = critter.x;
            spark.y = critter.y;
            spark.vx = (float) Math.cos(angle) * speed;
            spark.vy = (float) Math.sin(angle) * speed - dp(40);
            spark.size = dp(3 + random.nextInt(6));
            spark.life = 0.52f + random.nextFloat() * 0.45f;
            spark.maxLife = spark.life;
            spark.rotation = random.nextInt(360);
            spark.spin = -240 + random.nextInt(481);
            spark.color = random.nextBoolean() ? critter.color : BODY_COLORS[random.nextInt(BODY_COLORS.length)];
            spark.star = random.nextBoolean();
            sparks.add(spark);
        }
    }

    private Critter createCritter() {
        Critter critter = new Critter();
        critter.size = dp(34 + random.nextInt(24));
        float margin = critter.size * 0.85f;
        critter.x = margin + random.nextFloat() * Math.max(dp(1), getWidth() - margin * 2);
        critter.y = -critter.size - random.nextInt(Math.max(1, (int) dp(180)));
        critter.speed = dp(42 + random.nextInt(34) + Math.min(36, score));
        critter.drift = dp(15 + random.nextInt(24));
        critter.phase = random.nextFloat() * (float) Math.PI * 2f;
        critter.wobbleSpeed = 1.0f + random.nextFloat() * 1.9f;
        critter.color = BODY_COLORS[random.nextInt(BODY_COLORS.length)];
        critter.mood = random.nextInt(3);
        return critter;
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }

    private int darken(int color, float amount) {
        return Color.rgb(
                Math.max(0, (int) (Color.red(color) * (1f - amount))),
                Math.max(0, (int) (Color.green(color) * (1f - amount))),
                Math.max(0, (int) (Color.blue(color) * (1f - amount))));
    }

    private int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }

    private double TWO_PI() {
        return Math.PI * 2.0;
    }

    private static class Critter {
        float x;
        float y;
        float size;
        float speed;
        float drift;
        float phase;
        float wobbleSpeed;
        int color;
        int mood;
    }

    private static class Spark {
        float x;
        float y;
        float vx;
        float vy;
        float size;
        float life;
        float maxLife;
        float rotation;
        float spin;
        int color;
        boolean star;
    }
}
