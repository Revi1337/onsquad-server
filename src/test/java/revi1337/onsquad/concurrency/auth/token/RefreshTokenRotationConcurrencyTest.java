package revi1337.onsquad.concurrency.auth.token;

import static org.assertj.core.api.SoftAssertions.assertSoftly;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import revi1337.onsquad.auth.token.application.JsonWebTokenEvaluator;
import revi1337.onsquad.auth.token.application.JsonWebTokenManager;
import revi1337.onsquad.auth.token.application.JsonWebTokenProvider;
import revi1337.onsquad.auth.token.domain.error.TokenException;
import revi1337.onsquad.auth.token.domain.model.JsonWebToken;
import revi1337.onsquad.auth.token.domain.model.RefreshToken;
import revi1337.onsquad.auth.token.infrastructure.TokenProperties;
import revi1337.onsquad.auth.token.infrastructure.persistence.RedisRefreshTokenStorage;
import revi1337.onsquad.common.config.system.properties.OnsquadProperties;
import revi1337.onsquad.common.container.RedisTestContainerInitializer;
import revi1337.onsquad.member.application.dto.MemberSummary;
import revi1337.onsquad.member.domain.vo.UserType;

@Disabled("동시성 테스트는 스레드 간 격리 문제로 인해 수동 검증 시에만 단독 실행한다. (CI/CD 에서 문제 발생 가능)")
@Tag("concurrency")
@TestPropertySource(properties = {
        "onsquad.token.access-token.attributes.expired=5m",
        "onsquad.token.access-token.attributes.secret-key=11111111111111111111111111111111111111111111111111111111111111111111111111111111",
        "onsquad.token.refresh-token.attributes.expired=1d",
        "onsquad.token.refresh-token.attributes.secret-key=22222222222222222222222222222222222222222222222222222222222222222222222222222222"
})
@EnableConfigurationProperties({TokenProperties.class, OnsquadProperties.class})
@Import({JsonWebTokenProvider.class, JsonWebTokenEvaluator.class, RedisRefreshTokenStorage.class})
@ContextConfiguration(initializers = RedisTestContainerInitializer.class)
@ImportAutoConfiguration(RedisAutoConfiguration.class)
@ExtendWith(SpringExtension.class)
class RefreshTokenRotationConcurrencyTest {

    private static final int THREAD_COUNT = 20;

    @Autowired
    private TokenProperties tokenProperties;

    @Autowired
    private JsonWebTokenProvider jsonWebTokenProvider;

    @Autowired
    private JsonWebTokenEvaluator jsonWebTokenEvaluator;

    @Autowired
    private RedisRefreshTokenStorage refreshTokenStorage;

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    private final MemberSummary summary = new MemberSummary(1L, "revi1337@gmail.com", "password", UserType.GENERAL);

    @BeforeEach
    void setUp() {
        stringRedisTemplate.execute((RedisCallback<Void>) connection -> {
            connection.serverCommands().flushAll();
            return null;
        });
    }

    @Test
    @DisplayName("같은 RefreshToken 으로 동시에 20개의 교체 요청이 올 때, 단 하나만 성공(true)하고 저장값은 성공한 요청의 새 토큰이어야 한다.")
    void rotateTokenOnlyOnceStorage() {
        // given
        String presented = "presented-refresh-token";
        Duration expire = Duration.ofDays(1);
        refreshTokenStorage.saveToken(summary.id(), refreshToken(presented, expire), expire);

        // when
        ConcurrentLinkedQueue<String> winners = new ConcurrentLinkedQueue<>();
        AtomicInteger failCount = new AtomicInteger(0);
        runConcurrently(index -> {
            String newValue = "new-refresh-token-" + index;
            boolean rotated = refreshTokenStorage.rotateToken(summary.id(), presented, refreshToken(newValue, expire), expire);
            if (rotated) {
                winners.add(newValue);
            } else {
                failCount.incrementAndGet();
            }
        });

        // then
        assertSoftly(softly -> {
            softly.assertThat(winners).as("교체 성공은 반드시 1번만 발생한다.").hasSize(1);
            softly.assertThat(failCount.get()).as("나머지는 모두 실패해야 한다.").isEqualTo(THREAD_COUNT - 1);
            softly.assertThat(refreshTokenStorage.findTokenBy(summary.id()))
                    .as("최종 저장값은 성공한 요청의 새 토큰이다.")
                    .map(RefreshToken::value)
                    .hasValue(winners.peek());
        });
    }

    @Test
    @DisplayName("같은 RefreshToken 으로 동시에 20개의 재발급 요청이 올 때, 단 하나만 성공하고 나머지는 NotFoundRefresh 예외가 발생하며 저장값은 성공한 요청의 새 토큰이어야 한다.")
    void reissueOnlyOnceManager() {
        // given
        JsonWebTokenManager manager = new JsonWebTokenManager(
                tokenProperties, jsonWebTokenProvider, jsonWebTokenEvaluator, refreshTokenStorage
        );
        JsonWebToken issued = manager.issueJsonWebToken(summary, Instant.now());

        // when
        ConcurrentLinkedQueue<JsonWebToken> winners = new ConcurrentLinkedQueue<>();
        AtomicInteger notFoundCount = new AtomicInteger(0);
        AtomicReference<Throwable> unexpected = new AtomicReference<>();
        runConcurrently(index -> {
            try {
                winners.add(manager.reissueJsonWebToken(summary, issued.refreshToken(), Instant.now()));
            } catch (TokenException.NotFoundRefresh e) {
                notFoundCount.incrementAndGet();
            } catch (Throwable t) {
                unexpected.compareAndSet(null, t);
            }
        });

        // then
        assertSoftly(softly -> {
            softly.assertThat(unexpected.get()).as("예상치 못한 예외가 없어야 한다.").isNull();
            softly.assertThat(winners).as("재발급 성공은 반드시 1번만 발생한다.").hasSize(1);
            softly.assertThat(notFoundCount.get()).as("나머지는 모두 NotFoundRefresh 예외다.").isEqualTo(THREAD_COUNT - 1);
            softly.assertThat(refreshTokenStorage.findTokenBy(summary.id()))
                    .as("최종 저장값은 성공한 요청의 새 RefreshToken 이다.")
                    .map(RefreshToken::value)
                    .hasValue(winners.peek().refreshToken());
        });
    }

    private void runConcurrently(java.util.function.IntConsumer task) {
        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
        CountDownLatch startLatch = new CountDownLatch(1);
        List<CompletableFuture<Void>> futures = new ArrayList<>();
        for (int i = 0; i < THREAD_COUNT; i++) {
            int index = i;
            futures.add(CompletableFuture.runAsync(() -> {
                waitToStart(startLatch);
                task.accept(index);
            }, executor));
        }
        startLatch.countDown();
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
        executor.shutdown();
    }

    private RefreshToken refreshToken(String value, Duration expire) {
        return new RefreshToken(summary.id(), value, new Date(Instant.now().plus(expire).toEpochMilli()));
    }

    private void waitToStart(CountDownLatch start) {
        try {
            start.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
