package service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import model.enums.OperationResult;
import model.response.PrescriptionCreationResponse;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;

@Aspect
@Order(Ordered.LOWEST_PRECEDENCE - 1)
@Component
@Slf4j
@RequiredArgsConstructor
public class PrescriptionOperationAspect {
    private final PrescriptionOperationLogger operationLogger;

    @Around("@annotation(logOperation)")
    public Object execute(ProceedingJoinPoint call, LogOperation logOperation) throws Throwable {
        Object response = null;
        try {
            response = call.proceed();
            return response;
        } finally {
            writeLog(logOperation, call, response);
        }
    }

    private void writeLog(LogOperation operation, ProceedingJoinPoint call, Object response) {
        try {
            boolean success = response != null && !Boolean.FALSE.equals(response);
            OperationResult result = success ? OperationResult.SUCCESS : OperationResult.FAIL;
            operationLogger.logPrescriptionOperation(operation.value(), result, prescriptionId(call, response));
        } catch (RuntimeException error) {
            log.warn("Reçete işlem kaydı yazılamadı.");
        }
    }

    private Long prescriptionId(ProceedingJoinPoint call, Object response) {
        if (response instanceof PrescriptionCreationResponse created) {
            return created.getId();
        }
        Method method = ((MethodSignature) call.getSignature()).getMethod();
        Parameter[] parameters = AopUtils.getMostSpecificMethod(method, call.getTarget().getClass()).getParameters();
        Object[] arguments = call.getArgs();
        for (int i = 0; i < parameters.length; i++) {
            if (parameters[i].isAnnotationPresent(LogPrescriptionId.class) && arguments[i] instanceof Long id) {
                return id;
            }
        }
        return null;
    }
}
