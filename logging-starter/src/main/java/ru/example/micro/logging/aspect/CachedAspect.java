package ru.example.micro.logging.aspect;

import com.github.benmanes.caffeine.cache.Cache;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import ru.example.micro.logging.annotation.Cached;

import java.util.Arrays;

@Aspect
@Component
public class CachedAspect {

    private final Cache<Object, Object> cache;

    public CachedAspect(Cache<Object, Object> cache) {
        this.cache = cache;
    }

    @Around("@annotation(ru.example.micro.logging.annotation.Cached)")
    public Object cacheMethod(ProceedingJoinPoint joinPoint) throws Throwable {
        Object key = generateKey(joinPoint);

        Object cachedValue = cache.getIfPresent(key);
        if (cachedValue != null) {
            System.out.println("[CachedAspect] cache hit for key: " + key);
            return cachedValue;
        }

        Object result = joinPoint.proceed();

        if (result != null) {
            cache.put(key, result);
            System.out.println("[CachedAspect] cache put for key: " + key);
        }

        return result;
    }

    private Object generateKey(ProceedingJoinPoint joinPoint) {
        Object[] args = joinPoint.getArgs();
        if (args != null && args.length == 1) {
            return args[0]; // primary key
        }
        return Arrays.hashCode(args); // общий кэш
    }
}
