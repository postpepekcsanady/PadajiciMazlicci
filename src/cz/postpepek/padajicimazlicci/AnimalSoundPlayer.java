package cz.postpepek.padajicimazlicci;

import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;

import java.util.Random;

public class AnimalSoundPlayer {
    private static final int SAMPLE_RATE = 22050;
    private static final double TWO_PI = Math.PI * 2.0;

    private final Random random = new Random();
    private int nextSound;

    public void playRandom() {
        final short[] data;
        switch (nextSound++ % 6) {
            case 0:
                data = createCat();
                break;
            case 1:
                data = createDog();
                break;
            case 2:
                data = createCow();
                break;
            case 3:
                data = createBird();
                break;
            case 4:
                data = createSheep();
                break;
            default:
                data = createDuck();
                break;
        }

        new Thread(new Runnable() {
            @Override
            public void run() {
                play(data);
            }
        }, "critter-animal-sound").start();
    }

    private void play(short[] data) {
        AudioTrack track = null;
        try {
            int minBuffer = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT);
            int bufferSize = Math.max(minBuffer, data.length * 2);

            track = new AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSize,
                    AudioTrack.MODE_STREAM);
            track.setStereoVolume(1.0f, 1.0f);
            track.play();
            track.write(data, 0, data.length);
            Thread.sleep((long) (data.length * 1000f / SAMPLE_RATE) + 40);
        } catch (Exception ignored) {
            // Sound must never crash the game.
        } finally {
            if (track != null) {
                track.stop();
                track.release();
            }
        }
    }

    private short[] createCat() {
        final double[] phase = {0.0};
        return create(0.82f, new Generator() {
            @Override
            public double value(float t, float p) {
                double freq = 920 - 570 * p + Math.sin(p * 58) * 45;
                phase[0] += TWO_PI * freq / SAMPLE_RATE;
                double env = Math.sin(Math.PI * p);
                return (Math.sin(phase[0]) + Math.sin(phase[0] * 2.03) * 0.22) * env * 0.98;
            }
        });
    }

    private short[] createDog() {
        final double[] phase = {0.0};
        return create(0.62f, new Generator() {
            @Override
            public double value(float t, float p) {
                boolean burst = t < 0.18f || (t > 0.28f && t < 0.48f);
                if (!burst) {
                    return 0.0;
                }
                float local = t < 0.18f ? t / 0.18f : (t - 0.28f) / 0.20f;
                double freq = 145 + Math.sin(t * 84) * 26;
                phase[0] += TWO_PI * freq / SAMPLE_RATE;
                double env = Math.sin(Math.PI * Math.min(1.0f, local));
                double noise = (random.nextDouble() * 2.0 - 1.0) * 0.50;
                return (Math.sin(phase[0]) * 0.78 + noise) * env * 0.95;
            }
        });
    }

    private short[] createCow() {
        final double[] phase = {0.0};
        return create(1.05f, new Generator() {
            @Override
            public double value(float t, float p) {
                double freq = 82 + Math.sin(p * 20) * 14;
                phase[0] += TWO_PI * freq / SAMPLE_RATE;
                double env = Math.sin(Math.PI * p);
                return (Math.sin(phase[0]) + Math.sin(phase[0] * 0.5) * 0.7) * env * 0.90;
            }
        });
    }

    private short[] createBird() {
        final double[] phase = {0.0};
        return create(0.55f, new Generator() {
            @Override
            public double value(float t, float p) {
                float slot = (t * 10f) % 1f;
                double env = slot < 0.52f ? Math.sin(Math.PI * slot / 0.52f) : 0.0;
                double freq = 1320 + Math.sin(t * 96) * 300 + slot * 520;
                phase[0] += TWO_PI * freq / SAMPLE_RATE;
                return Math.sin(phase[0]) * env * 0.96;
            }
        });
    }

    private short[] createSheep() {
        final double[] phase = {0.0};
        return create(0.82f, new Generator() {
            @Override
            public double value(float t, float p) {
                double freq = 420 + Math.sin(p * 130) * 95;
                phase[0] += TWO_PI * freq / SAMPLE_RATE;
                double env = Math.sin(Math.PI * p);
                return (Math.sin(phase[0]) + Math.sin(p * 190) * 0.26) * env * 0.96;
            }
        });
    }

    private short[] createDuck() {
        final double[] phase = {0.0};
        return create(0.52f, new Generator() {
            @Override
            public double value(float t, float p) {
                double freq = 300 - p * 60 + Math.sin(p * 44) * 28;
                phase[0] += TWO_PI * freq / SAMPLE_RATE;
                double env = Math.sin(Math.PI * p);
                double square = Math.sin(phase[0]) > 0 ? 1.0 : -1.0;
                double noise = (random.nextDouble() * 2.0 - 1.0) * 0.22;
                return (square * 0.72 + noise) * env * 0.94;
            }
        });
    }

    private short[] create(float seconds, Generator generator) {
        int count = (int) (SAMPLE_RATE * seconds);
        short[] data = new short[count];
        for (int i = 0; i < count; i++) {
            float t = i / (float) SAMPLE_RATE;
            float p = i / (float) Math.max(1, count - 1);
            data[i] = sample(generator.value(t, p));
        }
        return data;
    }

    private short sample(double value) {
        value = Math.max(-1.0, Math.min(1.0, value));
        return (short) (value * Short.MAX_VALUE);
    }

    private interface Generator {
        double value(float t, float p);
    }
}
