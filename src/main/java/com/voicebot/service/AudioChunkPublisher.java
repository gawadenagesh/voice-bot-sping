package com.voicebot.service;

import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.reactivestreams.Publisher;
import org.reactivestreams.Subscriber;
import org.reactivestreams.Subscription;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.services.transcribestreaming.model.AudioEvent;
import software.amazon.awssdk.services.transcribestreaming.model.AudioStream;

/**
 * Publishes an in-memory audio buffer to Amazon Transcribe's streaming API as a sequence of
 * {@link AudioEvent} chunks. Single-use: a new instance is created per transcription request.
 */
final class AudioChunkPublisher implements Publisher<AudioStream> {

    private static final int CHUNK_BYTES = 8_192;

    private final byte[] audio;

    AudioChunkPublisher(byte[] audio) {
        this.audio = audio;
    }

    @Override
    public void subscribe(Subscriber<? super AudioStream> subscriber) {
        subscriber.onSubscribe(new ChunkSubscription(subscriber, audio));
    }

    private static final class ChunkSubscription implements Subscription {

        private final Subscriber<? super AudioStream> subscriber;
        private final byte[] audio;
        private final AtomicInteger offset = new AtomicInteger(0);
        private final AtomicBoolean done = new AtomicBoolean(false);

        private ChunkSubscription(Subscriber<? super AudioStream> subscriber, byte[] audio) {
            this.subscriber = subscriber;
            this.audio = audio;
        }

        @Override
        public synchronized void request(long n) {
            if (done.get() || n <= 0) {
                return;
            }
            for (long i = 0; i < n; i++) {
                int start = offset.get();
                if (start >= audio.length) {
                    if (done.compareAndSet(false, true)) {
                        subscriber.onComplete();
                    }
                    return;
                }
                int end = Math.min(start + CHUNK_BYTES, audio.length);
                offset.set(end);
                subscriber.onNext(AudioEvent.builder()
                        .audioChunk(SdkBytes.fromByteBuffer(ByteBuffer.wrap(audio, start, end - start)))
                        .build());
            }
        }

        @Override
        public void cancel() {
            done.set(true);
        }
    }
}
