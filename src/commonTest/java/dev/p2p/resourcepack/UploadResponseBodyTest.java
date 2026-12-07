package dev.p2p.resourcepack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Flow;
import org.junit.jupiter.api.Test;

final class UploadResponseBodyTest {
    @Test
    void readsAtMost64KiB() throws Exception {
        var body = McPacksUploader.uploadResponseBody();
        body.onSubscribe(new Subscription());
        body.onNext(List.of(ByteBuffer.wrap(new byte[65_536])));
        body.onComplete();
        assertEquals(65_536, body.getBody().toCompletableFuture().get().length());
    }

    @Test
    void cancelsWhenChunksExceed64KiB() {
        HttpResponse.BodySubscriber<String> body = McPacksUploader.uploadResponseBody();
        var subscription = new Subscription();
        body.onSubscribe(subscription);
        body.onNext(List.of(ByteBuffer.wrap(new byte[48_000])));
        body.onNext(List.of(ByteBuffer.wrap(new byte[18_000])));
        var failure = assertThrows(ExecutionException.class, body.getBody().toCompletableFuture()::get);
        assertInstanceOf(IOException.class, failure.getCause());
        assertTrue(subscription.cancelled);
    }

    private static final class Subscription implements Flow.Subscription {
        private boolean cancelled;
        @Override public void request(long count) {}
        @Override public void cancel() { cancelled = true; }
    }
}
