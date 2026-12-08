package com.snowvalley.common;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 全局异常处理：HTTP 状态码与业务码严格对应，对外不返回堆栈。
 */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<Result<Object>> handleBusiness(BusinessException ex, HttpServletRequest request) {
        Result<Object> body = Result.failure(ex.getResultCode(), ex.getMessage(), ex.getData());
        markBizCode(request, body.getCode());
        return ResponseEntity.status(ex.getResultCode().getHttpStatus()).body(body);
    }

    @ExceptionHandler(BindException.class)
    public ResponseEntity<Result<Object>> handleBind(BindException ex, HttpServletRequest request) {
        List<Map<String, String>> errors = new ArrayList<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            errors.add(fieldError(fieldError.getField(),
                    fieldError.getDefaultMessage() == null ? "参数不合法" : fieldError.getDefaultMessage()));
        }
        return badRequest(request, errors, "参数校验失败");
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Result<Object>> handleConstraintViolation(ConstraintViolationException ex,
                                                                    HttpServletRequest request) {
        List<Map<String, String>> errors = new ArrayList<>();
        ex.getConstraintViolations().forEach(violation -> {
            String path = violation.getPropertyPath().toString();
            String field = path.contains(".") ? path.substring(path.lastIndexOf('.') + 1) : path;
            errors.add(fieldError(field, violation.getMessage()));
        });
        return badRequest(request, errors, "参数校验失败");
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<Result<Object>> handleMethodValidation(HandlerMethodValidationException ex,
                                                                 HttpServletRequest request) {
        List<Map<String, String>> errors = List.of(fieldError("参数", "请求参数校验失败"));
        return badRequest(request, errors, "参数校验失败");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Result<Object>> handleMissingParameter(MissingServletRequestParameterException ex,
                                                                 HttpServletRequest request) {
        List<Map<String, String>> errors = List.of(fieldError(ex.getParameterName(), "缺少必填参数"));
        return badRequest(request, errors, "缺少参数: " + ex.getParameterName());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Result<Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex,
                                                             HttpServletRequest request) {
        List<Map<String, String>> errors = List.of(fieldError(ex.getName(), "参数类型不正确"));
        return badRequest(request, errors, "参数类型不正确: " + ex.getName());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Result<Object>> handleUnreadable(HttpMessageNotReadableException ex,
                                                           HttpServletRequest request) {
        List<Map<String, String>> errors = List.of(fieldError("body", "请求体格式不正确"));
        return badRequest(request, errors, "请求体格式不正确");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Result<Object>> handleNotFound(NoResourceFoundException ex, HttpServletRequest request) {
        Result<Object> body = Result.failure(ResultCode.NOT_FOUND);
        markBizCode(request, body.getCode());
        return ResponseEntity.status(ResultCode.NOT_FOUND.getHttpStatus()).body(body);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Result<Object>> handleMethodNotAllowed(HttpRequestMethodNotSupportedException ex,
                                                                 HttpServletRequest request) {
        Result<Object> body = Result.failure(ResultCode.METHOD_NOT_ALLOWED);
        markBizCode(request, body.getCode());
        return ResponseEntity.status(ResultCode.METHOD_NOT_ALLOWED.getHttpStatus()).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Result<Object>> handleUnknown(Exception ex, HttpServletRequest request) {
        String requestId = MDC.get("requestId");
        log.error("Unhandled exception requestId={} method={} uri={}",
                requestId, request.getMethod(), request.getRequestURI(), ex);
        Result<Object> body = Result.failure(ResultCode.INTERNAL_ERROR);
        markBizCode(request, body.getCode());
        return ResponseEntity.status(ResultCode.INTERNAL_ERROR.getHttpStatus()).body(body);
    }

    private ResponseEntity<Result<Object>> badRequest(HttpServletRequest request,
                                                      List<Map<String, String>> errors,
                                                      String fallbackMessage) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("fieldErrors", errors);
        String message = errors.isEmpty()
                ? fallbackMessage
                : errors.get(0).get("field") + ": " + errors.get(0).get("message");
        Result<Object> body = Result.failure(ResultCode.BAD_REQUEST, message, data);
        markBizCode(request, body.getCode());
        return ResponseEntity.status(ResultCode.BAD_REQUEST.getHttpStatus()).body(body);
    }

    private Map<String, String> fieldError(String field, String message) {
        Map<String, String> error = new LinkedHashMap<>();
        error.put("field", field);
        error.put("message", message);
        return error;
    }

    private void markBizCode(HttpServletRequest request, int code) {
        request.setAttribute("bizCode", code);
    }
}
