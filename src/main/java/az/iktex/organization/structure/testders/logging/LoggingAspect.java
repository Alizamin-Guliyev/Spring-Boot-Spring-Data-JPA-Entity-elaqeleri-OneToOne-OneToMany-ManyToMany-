package az.iktex.organization.structure.testders.logging;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Set;

@Slf4j
@Aspect
@Component
public class LoggingAspect {

    // Adı bu sözlərdən birini saxlayan parametrlərin dəyəri loga düşmür (*** yazılır).
    // Request record-ları (məs. LoginRequest) isə toString()-də şifrəni/tokeni özləri gizlədir
    private static final Set<String> SENSITIVE_PARAMS = Set.of(
            "password", "oldpassword", "newpassword", "refreshtoken", "accesstoken", "token", "secret");
    private static final String MASK = "***";

    @Pointcut("within(az.iktex.organization.structure.testders.controller..*)")
    public void controllerLayer() {}

    @Pointcut("within(az.iktex.organization.structure.testders.service..*)")
    public void serviceLayer() {}

    @Around("controllerLayer() || serviceLayer()")
    public Object logAround(ProceedingJoinPoint pjp) throws Throwable {
        MethodSignature signature = (MethodSignature) pjp.getSignature();
        String method = signature.getDeclaringType().getSimpleName() + "." + signature.getName();
        boolean controller = pjp.getTarget().getClass().getPackageName().contains(".controller");

        log(controller, "--> {} args={}", method, maskArgs(signature.getParameterNames(), pjp.getArgs()));
        long start = System.currentTimeMillis();
        try {
            Object result = pjp.proceed();
            log(controller, "<-- {} ({} ms)", method, System.currentTimeMillis() - start);
            return result;
        } catch (Throwable ex) {
            // stack trace yazılmır (onu GlobalExceptionHandler yazır), exception udulmur – yenidən atılır
            log(controller, "<x- {} ({} ms) {}: {}", method, System.currentTimeMillis() - start,
                    ex.getClass().getSimpleName(), ex.getMessage());
            throw ex;
        }
    }

    // Controller – INFO, service – DEBUG
    private void log(boolean controller, String format, Object... args) {
        if (controller) {
            log.info(format, args);
        } else {
            log.debug(format, args);
        }
    }

    private String maskArgs(String[] names, Object[] args) {
        Object[] masked = args.clone();
        for (int i = 0; i < masked.length && names != null && i < names.length; i++) {
            String name = names[i].toLowerCase();
            if (SENSITIVE_PARAMS.stream().anyMatch(name::contains)) {
                masked[i] = MASK;
            }
        }
        return Arrays.toString(masked);
    }
}
