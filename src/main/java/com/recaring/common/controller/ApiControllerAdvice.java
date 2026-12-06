package com.recaring.common.controller;

import com.recaring.support.exception.AppException;
import com.recaring.support.exception.ErrorType;
import com.recaring.support.response.ApiResponse;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import org.springframework.web.util.DisconnectedClientHelper;

@Slf4j
@RestControllerAdvice
public class ApiControllerAdvice {

    @NullMarked
    @ExceptionHandler(AppException.class)
    public ResponseEntity<ApiResponse<@Nullable Object>> handleAppException(AppException e) {
        AppExceptionLogger.log(e);

        return new ResponseEntity<>(ApiResponse.error(e.getErrorType(), e.getData()), e.getErrorType().getStatus());
    }

    @NullMarked
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<ApiResponse<@Nullable Object>> handleOptimisticLockException(ObjectOptimisticLockingFailureException e) {
        log.warn("[OptimisticLock : Conflict]: message={}", e.getMessage());
        return new ResponseEntity<>(ApiResponse.error(ErrorType.NOTIFICATION_SETTING_UPDATE_CONFLICT, null), HttpStatus.CONFLICT);
    }

    @NullMarked
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<@Nullable Object>> handleDataIntegrityViolationException(DataIntegrityViolationException e) {
        log.warn("[DataIntegrity : ConstraintViolated]: type={} | constraint={}",
                e.getMostSpecificCause().getClass().getSimpleName(), constraintNameOf(e));
        return new ResponseEntity<>(ApiResponse.error(ErrorType.DUPLICATE_RESOURCE, null), HttpStatus.CONFLICT);
    }

    private String constraintNameOf(DataIntegrityViolationException e) {
        if (e.getCause() instanceof org.hibernate.exception.ConstraintViolationException hibernateCause) {
            return hibernateCause.getConstraintName();
        }
        return "unknown";
    }

    @NullMarked
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<@Nullable Object>> handleValidationException(MethodArgumentNotValidException e) {
        log.warn("[RequestValidation : BodyInvalid]: message={}", e.getMessage());
        return new ResponseEntity<>(ApiResponse.error(ErrorType.INVALID_ACCESS_PATH, null), HttpStatus.BAD_REQUEST);
    }

    @NullMarked
    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ApiResponse<@Nullable Object>> handleRequestParamException(Exception e) {
        log.warn("[RequestValidation : ParamBindFailed]: message={}", e.getMessage());
        return new ResponseEntity<>(ApiResponse.error(ErrorType.INVALID_ACCESS_PATH, null), HttpStatus.BAD_REQUEST);
    }

    @NullMarked
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<@Nullable Object>> handleMessageNotReadableException(HttpMessageNotReadableException e) {
        log.warn("[RequestValidation : BodyParseFailed]: message={}", e.getMessage());
        return new ResponseEntity<>(ApiResponse.error(ErrorType.INVALID_ACCESS_PATH, null), HttpStatus.BAD_REQUEST);
    }

    @NullMarked
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<@Nullable Object>> handleConstraintViolationException(ConstraintViolationException e) {
        log.warn("[RequestValidation : ParamConstraintViolated]: message={}", e.getMessage());
        return new ResponseEntity<>(ApiResponse.error(ErrorType.INVALID_ACCESS_PATH, null), HttpStatus.BAD_REQUEST);
    }

    @NullMarked
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<@Nullable Object>> handleNoResourceFound(NoResourceFoundException e) {
        log.info("[RequestRouting : ResourceNotFound]: method={} | path={}", e.getHttpMethod(), e.getResourcePath());
        return new ResponseEntity<>(ApiResponse.error(ErrorType.RESOURCE_NOT_FOUND, null), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(AsyncRequestNotUsableException.class)
    public void handleAsyncRequestNotUsable(AsyncRequestNotUsableException e) {
        log.debug("[SseEvent : ConnectionClosed]: message={}", e.getMessage());
    }

    @NullMarked
    @ExceptionHandler(Exception.class)
    public @Nullable ResponseEntity<ApiResponse<@Nullable Object>> handleException(Exception e) {
        if (DisconnectedClientHelper.isClientDisconnectedException(e)) {
            log.warn("[ResponseWrite : ClientDisconnected]: type={} | message={}", e.getClass().getName(), e.getMessage());
            return null;
        }
        printExceptionLog(e);
        return new ResponseEntity<>(ApiResponse.error(ErrorType.DEFAULT_ERROR, null), HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private void printExceptionLog(Exception e) {
        log.error("[UnhandledException : SystemError]: type={} | message={}",
                e.getClass().getName(), e.getMessage(), e);
    }
}
