package com.hmdp.audit;

import com.hmdp.dto.UserDTO;
import com.hmdp.utils.UserHolder;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Slf4j
@Aspect
@Component
public class AuditLogAspect {

    @Around("@annotation(auditLog)")
    public Object record(ProceedingJoinPoint point, AuditLog auditLog) throws Throwable {
        long started = System.currentTimeMillis();
        UserDTO user = UserHolder.getUser();
        Long userId = user == null ? null : user.getId();
        try {
            Object result = point.proceed();
            log.info("audit action={} userId={} method={} success=true durationMs={}",
                    auditLog.value(), userId, point.getSignature().toShortString(),
                    System.currentTimeMillis() - started);
            return result;
        } catch (Throwable throwable) {
            log.warn("audit action={} userId={} method={} success=false durationMs={} error={}",
                    auditLog.value(), userId, point.getSignature().toShortString(),
                    System.currentTimeMillis() - started, throwable.getMessage());
            throw throwable;
        }
    }
}

