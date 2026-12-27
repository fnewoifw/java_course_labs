package space.cosmocats.marketplace.shared.web;

import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import space.cosmocats.marketplace.shared.domain.BusinessRuleViolationException;
import space.cosmocats.marketplace.shared.domain.ResourceConflictException;
import space.cosmocats.marketplace.shared.domain.ResourceNotFoundException;
import space.cosmocats.marketplace.shared.integration.ExternalServiceException;
import space.cosmocats.marketplace.shared.paging.InvalidPageSpecException;

/**
 * Every error leaves the API as an RFC 9457 problem detail ({@code application/problem+json}).
 * Spring's own errors (405, 406, 415, unknown path...) already come out that way from the base class;
 * below we only reshape validation errors and map our exceptions:
 * <pre>
 * 400 validation         - bean validation, wrong parameter type, page out of range ("errors" lists every field)
 * 400 malformed-request  - body missing or not JSON
 * 404 not-found          - {@link ResourceNotFoundException}
 * 409 conflict           - {@link ResourceConflictException}, or a database constraint that still caught a clash
 * 422 business-rule      - {@link BusinessRuleViolationException} ("rule" names the broken rule)
 * 502 external-service   - {@link ExternalServiceException}; the cause is logged, not returned
 * 500 internal-error     - anything else; logged, never shown to the client
 * </pre>
 */
@Slf4j
@RestControllerAdvice
public class ProblemDetailsAdvice extends ResponseEntityExceptionHandler {

    static final String TYPE_BASE = "https://cosmo-cats.market/errors/";

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        boolean inBody = ex.getParameter().hasParameterAnnotation(RequestBody.class);
        List<InvalidParam> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> {
                    String detail = error.isBindingFailure() ? "has an invalid value" : messageOf(error);
                    return inBody
                            ? InvalidParam.inBody(error.getField(), detail)
                            : InvalidParam.inQuery(error.getField(), detail);
                })
                .toList();
        return handleExceptionInternal(ex, validationProblem(errors), headers, status, request);
    }

    /** Constraints placed directly on {@code @RequestParam}/{@code @PathVariable} arguments. */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(HandlerMethodValidationException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<InvalidParam> errors = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> InvalidParam.inQuery(result.getMethodParameter().getParameterName(),
                                String.valueOf(error.getDefaultMessage()))))
                .toList();
        return handleExceptionInternal(ex, validationProblem(errors), headers, HttpStatus.BAD_REQUEST, request);
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String name = ex instanceof MethodArgumentTypeMismatchException mismatch
                ? mismatch.getName()
                : String.valueOf(ex.getPropertyName());
        String expected = ex.getRequiredType() == null ? "value" : ex.getRequiredType().getSimpleName();
        ProblemDetail problem = validationProblem(List.of(InvalidParam.inQuery(name, "must be a valid " + expected)));
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleMissingServletRequestParameter(MissingServletRequestParameterException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        ProblemDetail problem = validationProblem(List.of(InvalidParam.inQuery(ex.getParameterName(), "is required")));
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        log.debug("Unreadable request body: {}", ex.getMessage());
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "malformed-request", "Malformed request",
                "Request body is missing or is not valid JSON.");
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    @ExceptionHandler(InvalidPageSpecException.class)
    ProblemDetail onInvalidPage(InvalidPageSpecException ex) {
        return validationProblem(List.of(InvalidParam.inQuery(ex.parameter(), ex.getMessage())));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    ProblemDetail onNotFound(ResourceNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "not-found", ex.resource() + " not found", ex.getMessage());
    }

    @ExceptionHandler(ResourceConflictException.class)
    ProblemDetail onConflict(ResourceConflictException ex) {
        log.info("Conflict: {}", ex.getMessage());
        return problem(HttpStatus.CONFLICT, "conflict", "Conflict", ex.getMessage());
    }

    /** E.g. deleting a product that orders still point to. The constraint name stays in the log. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail onDataIntegrity(DataIntegrityViolationException ex) {
        log.warn("Database constraint violated: {}", ex.getMostSpecificCause().getMessage());
        return problem(HttpStatus.CONFLICT, "conflict", "Conflict",
                "The change conflicts with data that already exists.");
    }

    @ExceptionHandler(BusinessRuleViolationException.class)
    ProblemDetail onBusinessRule(BusinessRuleViolationException ex) {
        log.info("Business rule '{}' violated: {}", ex.rule().code(), ex.getMessage());
        ProblemDetail problem = problem(HttpStatus.UNPROCESSABLE_CONTENT, "business-rule",
                "Business rule violated", ex.getMessage());
        problem.setProperty("rule", ex.rule().code());
        return problem;
    }

    @ExceptionHandler(ExternalServiceException.class)
    ProblemDetail onExternalService(ExternalServiceException ex) {
        log.warn("External service '{}' failed: {}", ex.service(), ex.getMessage(), ex.getCause());
        ProblemDetail problem = problem(HttpStatus.BAD_GATEWAY, "external-service", "External service unavailable",
                "A service we depend on did not answer properly. Please try again later.");
        problem.setProperty("service", ex.service());
        return problem;
    }

    /** No Bearer token, or a token that is expired, badly signed or meant for another service. */
    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ProblemDetail> onUnauthenticated(AuthenticationException ex) {
        log.debug("Request is not authenticated: {}", ex.getMessage());
        String detail = ex instanceof OAuth2AuthenticationException
                ? "The access token is invalid or expired."
                : "A Bearer access token is required.";
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
                .body(problem(HttpStatus.UNAUTHORIZED, "unauthorized", "Unauthorized", detail));
    }

    /** Signed in, but the role is not enough, e.g. a USER trying to change the catalog. */
    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail onAccessDenied(AccessDeniedException ex) {
        log.info("Access denied: {}", ex.getMessage());
        return problem(HttpStatus.FORBIDDEN, "forbidden", "Forbidden",
                "You are not allowed to do this.");
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail onUnexpected(Exception ex, WebRequest request) {
        log.error("Unexpected error on {}", request.getDescription(false), ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "internal-error", "Internal server error",
                "Something went wrong on our side. Please try again later.");
    }

    /** {@code instance} is left empty here: Spring fills it with the request path when the response is written. */
    static ProblemDetail problem(HttpStatus status, String type, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(TYPE_BASE + type));
        problem.setTitle(title);
        return problem;
    }

    private static ProblemDetail validationProblem(List<InvalidParam> errors) {
        List<InvalidParam> sorted = errors.stream().sorted(Comparator.comparing(InvalidParam::target)).toList();
        String detail = sorted.stream()
                .map(error -> "%s '%s' %s.".formatted(
                        error.parameter() != null ? "Parameter" : "Field", error.target(), error.detail()))
                .collect(Collectors.joining(" "));
        log.debug("Validation failed: {}", detail);
        ProblemDetail problem = problem(HttpStatus.BAD_REQUEST, "validation", "Validation failed",
                detail.isEmpty() ? "Request is invalid." : detail);
        problem.setProperty("errors", sorted);
        return problem;
    }

    private static String messageOf(FieldError error) {
        return error.getDefaultMessage() == null ? "is invalid" : error.getDefaultMessage();
    }
}
