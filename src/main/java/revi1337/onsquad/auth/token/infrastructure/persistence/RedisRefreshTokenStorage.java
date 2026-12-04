package revi1337.onsquad.auth.token.infrastructure.persistence;

import java.time.Duration;
import java.util.Collections;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;
import revi1337.onsquad.auth.token.application.RefreshTokenStorage;
import revi1337.onsquad.auth.token.domain.model.RefreshToken;
import revi1337.onsquad.common.constant.CacheConst.CacheFormat;
import revi1337.onsquad.common.constant.Sign;
import revi1337.onsquad.infrastructure.storage.redis.RedisCacheEvictor;

@Primary
@Component
@RequiredArgsConstructor
public class RedisRefreshTokenStorage implements RefreshTokenStorage {

    private static final String KEY_FORMAT = "refresh-token:user:%s";

    private static final String ATOMIC_ROTATE_TOKEN_LUA = """
            if redis.call('GET', KEYS[1]) == ARGV[1] then
                redis.call('SET', KEYS[1], ARGV[2], 'PX', ARGV[3])
                return 1
            else
                return 0
            end
            """;

    private static final RedisScript<Boolean> ATOMIC_ROTATE_TOKEN_SCRIPT = RedisScript.of(ATOMIC_ROTATE_TOKEN_LUA, Boolean.class);

    private final StringRedisTemplate stringRedisTemplate;

    @Override
    public long saveToken(Long memberId, RefreshToken refreshToken, Duration expireDuration) {
        String cacheName = getKey(String.valueOf(memberId));
        stringRedisTemplate.opsForValue().set(cacheName, refreshToken.value(), expireDuration);

        return refreshToken.expiredAt().getTime();
    }

    @Override
    public boolean rotateToken(Long memberId, String expectedTokenValue, RefreshToken newToken, Duration expireDuration) {
        String cacheName = getKey(String.valueOf(memberId));
        Boolean rotated = stringRedisTemplate.execute(
                ATOMIC_ROTATE_TOKEN_SCRIPT,
                Collections.singletonList(cacheName),
                expectedTokenValue,
                newToken.value(),
                String.valueOf(expireDuration.toMillis())
        );

        return Boolean.TRUE.equals(rotated);
    }

    @Override
    public Optional<RefreshToken> findTokenBy(Long memberId) {
        String cacheName = getKey(String.valueOf(memberId));

        return Optional.ofNullable(stringRedisTemplate.opsForValue().get(cacheName))
                .map(RefreshToken::new);
    }

    @Override
    public void deleteTokenBy(Long memberId) {
        String cacheName = getKey(String.valueOf(memberId));
        RedisCacheEvictor.unlinkKey(stringRedisTemplate, cacheName);
    }

    @Override
    public void deleteAll() {
        RedisCacheEvictor.scanKeysAndUnlink(stringRedisTemplate, getKey(Sign.ASTERISK));
    }

    private String getKey(String identifier) {
        String name = String.format(KEY_FORMAT, identifier);

        return String.format(CacheFormat.SIMPLE, name);
    }
}
