package com.owen.jamiiloans.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.AfterThrowing;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Slf4j
@RequiredArgsConstructor
public class AuditLoggingAspect {

    private final ObjectMapper objectMapper;

    /**
     * Log all service method calls
     */
    @Around("execution(* com.owen.jamiiloans.service..*(..))")

    public Object logServiceMethods(ProceedingJoinPoint joinPoint) throws Throwable {
        String methodName = joinPoint.getSignature().toShortString();
        String user = getCurrentUser();

        long startTime = System.currentTimeMillis();

        try {
            Object result = joinPoint.proceed();
            long duration = System.currentTimeMillis() - startTime;

            log.info("Service Call: {} | User: {} | Duration: {}ms",
                    methodName, user, duration);

            return result;
        } catch (Exception e) {
            long duration = System.currentTimeMillis() - startTime;
            log.error("Service Call Failed: {} | User: {} | Duration: {}ms | Error: {}",
                    methodName, user, duration, e.getMessage());
            throw e;
        }
    }

    /**
     * Log all loan state changes
     */
    @AfterReturning(
            pointcut = "execution(* com.owen.jamiiloans.service.LoanService.approveLoan(..))",
            returning = "result"
    )
    public void logLoanApproval(JoinPoint joinPoint, Object result) {
        String user = getCurrentUser();
        log.info("Loan Approval Action: User={} | Result={}", user, result);
    }

    /**
     * Log all authentication attempts
     */
    @AfterReturning(
            pointcut = "execution(* com.owen.jamiiloans.service.AuthService.login(..))",
            returning = "result"
    )
    public void logSuccessfulLogin(JoinPoint joinPoint, Object result) {
        Object[] args = joinPoint.getArgs();
        log.info("Successful Login: {}", args.length > 0 ? args[0] : "unknown");
    }

    @AfterThrowing(
            pointcut = "execution(* com.owen.jamiiloans.service.AuthService.login(..))",
            throwing = "error"
    )
    public void logFailedLogin(JoinPoint joinPoint, Throwable error) {
        Object[] args = joinPoint.getArgs();
        log.warn("Failed Login Attempt: {} | Reason: {}",
                args.length > 0 ? args[0] : "unknown", error.getMessage());
    }

    private String getCurrentUser() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            return auth != null ? auth.getName() : "anonymous";
        } catch (Exception e) {
            return "system";
        }
    }
}
