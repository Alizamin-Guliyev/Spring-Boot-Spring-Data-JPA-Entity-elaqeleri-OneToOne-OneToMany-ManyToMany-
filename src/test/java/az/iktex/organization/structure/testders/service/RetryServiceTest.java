package az.iktex.organization.structure.testders.service;

import org.junit.jupiter.api.Test;
import org.springframework.dao.ConcurrencyFailureException;

import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RetryServiceTest {

    private final RetryService retryService = new RetryService();

    @Test
    void retry_returnsResultOnFirstAttempt() {
        AtomicInteger calls = new AtomicInteger();

        String result = retryService.retry(() -> {
            calls.incrementAndGet();
            return "ok";
        });

        assertThat(result).isEqualTo("ok");
        assertThat(calls).hasValue(1);
    }

    @Test
    void retry_retriesAfterConflictAndSucceeds() {
        AtomicInteger calls = new AtomicInteger();

        String result = retryService.retry(() -> {
            if (calls.incrementAndGet() < 3) {
                throw new ConcurrencyFailureException("conflict");
            }
            return "ok";
        });

        assertThat(result).isEqualTo("ok");
        assertThat(calls).hasValue(3);
    }

    @Test
    void retry_rethrowsAfterThreeFailedAttempts() {
        AtomicInteger calls = new AtomicInteger();
        ConcurrencyFailureException conflict = new ConcurrencyFailureException("conflict");

        assertThatThrownBy(() -> retryService.retry(() -> {
            calls.incrementAndGet();
            throw conflict;
        })).isSameAs(conflict);
        assertThat(calls).hasValue(3);
    }

    @Test
    void retry_doesNotRetryOtherExceptions() {
        AtomicInteger calls = new AtomicInteger();
        IllegalStateException error = new IllegalStateException("boom");

        assertThatThrownBy(() -> retryService.retry(() -> {
            calls.incrementAndGet();
            throw error;
        })).isSameAs(error);
        assertThat(calls).hasValue(1);
    }
}
