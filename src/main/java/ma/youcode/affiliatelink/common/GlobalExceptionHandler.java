package ma.youcode.affiliatelink.common;

import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.common.exception.AffiliateLinkNotFoundException;
import ma.youcode.affiliatelink.common.exception.AlreadyParticipatingException;
import ma.youcode.affiliatelink.common.exception.BudgetExhaustedException;
import ma.youcode.affiliatelink.common.exception.RateLimitExceededException;
import ma.youcode.affiliatelink.common.exception.ClickNotFoundException;
import ma.youcode.affiliatelink.common.exception.CommissionNotFoundException;
import ma.youcode.affiliatelink.common.exception.BusinessRuleException;
import ma.youcode.affiliatelink.common.exception.CampaignNotFoundException;
import ma.youcode.affiliatelink.common.exception.CompanyNameAlreadyExistsException;
import ma.youcode.affiliatelink.common.exception.EmailAlreadyExistsException;
import ma.youcode.affiliatelink.common.exception.PostbackRefusal;
import ma.youcode.affiliatelink.common.enums.RaisonRefus;
import ma.youcode.affiliatelink.common.exception.InvalidCredentialsException;
import ma.youcode.affiliatelink.common.exception.InvalidRefreshTokenException;
import ma.youcode.affiliatelink.common.exception.InvalidRoleException;
import ma.youcode.affiliatelink.common.exception.InvalidStatusTransitionException;
import ma.youcode.affiliatelink.common.exception.OfferNotFoundException;
import ma.youcode.affiliatelink.common.exception.ProfileNotExistException;
import org.springframework.beans.TypeMismatchException;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import jakarta.servlet.ServletException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(EmailAlreadyExistsException.class)
    public ProblemDetail handleEmailAlreadyExists(EmailAlreadyExistsException exception) {
        log.warn("409 Email already exists: profile creation rejected");

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                exception.getMessage()
        );

        problem.setTitle("Email already exists");

        return problem;
    }

    @ExceptionHandler(CompanyNameAlreadyExistsException.class)
    public ProblemDetail handleCompanyNameAlreadyExists(CompanyNameAlreadyExistsException exception) {
        log.warn("409 Company name already exists: advertiser registration rejected");

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                exception.getMessage()
        );

        problem.setTitle("Company name already exists");

        return problem;
    }

    /**
     * A UNIQUE (or other integrity) constraint rejected the write: typically a duplicate that
     * slipped past the "exists" pre-checks because of a concurrent request (same e-mail,
     * same company name...). The SQL detail is logged but never returned to the client.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException exception) {
        log.warn("409 Data integrity violation: {}", exception.getMostSpecificCause().getClass().getSimpleName());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "The request conflicts with an existing resource"
        );

        problem.setTitle("Resource conflict");

        return problem;
    }

    @ExceptionHandler(ProfileNotExistException.class)
    public ProblemDetail handleProfileNotExiste(ProfileNotExistException exception) {
        log.warn("404 Profile not found: {}", exception.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.getMessage()
        );

        problem.setTitle("Profile not found");

        return problem;
    }

    @ExceptionHandler(OfferNotFoundException.class)
    public ProblemDetail handleOfferNotFound(OfferNotFoundException exception) {
        log.warn("404 Offer not found: {}", exception.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.getMessage()
        );

        problem.setTitle("Offer not found");

        return problem;
    }

    @ExceptionHandler(CampaignNotFoundException.class)
    public ProblemDetail handleCampaignNotFound(CampaignNotFoundException exception) {
        log.warn("404 Campaign not found: {}", exception.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.getMessage()
        );

        problem.setTitle("Campaign not found");

        return problem;
    }

    @ExceptionHandler(InvalidStatusTransitionException.class)
    public ProblemDetail handleInvalidStatusTransition(InvalidStatusTransitionException exception) {
        log.warn("409 Invalid status transition: {}", exception.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                exception.getMessage()
        );

        problem.setTitle("Invalid status transition");

        return problem;
    }

    @ExceptionHandler(AffiliateLinkNotFoundException.class)
    public ProblemDetail handleAffiliateLinkNotFound(AffiliateLinkNotFoundException exception) {
        log.warn("404 Affiliate link not found");

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.getMessage()
        );

        problem.setTitle("Affiliate link not found");

        return problem;
    }

    @ExceptionHandler(BudgetExhaustedException.class)
    public ProblemDetail handleBudgetExhausted(BudgetExhaustedException exception) {
        log.warn("409 Budget exhausted: {}", exception.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                exception.getMessage()
        );

        problem.setTitle("Budget épuisé");
        addRaison(problem, exception);

        return problem;
    }

    @ExceptionHandler(CommissionNotFoundException.class)
    public ProblemDetail handleCommissionNotFound(CommissionNotFoundException exception) {
        log.warn("404 Commission not found: {}", exception.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.getMessage()
        );

        problem.setTitle("Commission not found");

        return problem;
    }

    @ExceptionHandler(ClickNotFoundException.class)
    public ProblemDetail handleClickNotFound(ClickNotFoundException exception) {
        log.warn("404 Click not found");

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                exception.getMessage()
        );

        problem.setTitle("Click not found");
        addRaison(problem, exception);

        return problem;
    }

    @ExceptionHandler(AlreadyParticipatingException.class)
    public ProblemDetail handleAlreadyParticipating(AlreadyParticipatingException exception) {
        log.warn("409 Already participating: {}", exception.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                exception.getMessage()
        );

        problem.setTitle("Already participating");

        return problem;
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ProblemDetail handleBusinessRule(BusinessRuleException exception) {
        log.warn("409 Business rule violation: {}", exception.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                exception.getMessage()
        );

        problem.setTitle("Business rule violation");
        addRaison(problem, exception);

        return problem;
    }

    @ExceptionHandler(InvalidRoleException.class)
    public ProblemDetail handleInvalidRole(InvalidRoleException exception) {
        log.warn("400 Invalid role: {}", exception.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                exception.getMessage()
        );

        problem.setTitle("Invalid role");

        return problem;
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ProblemDetail handleInvalidCredentials(InvalidCredentialsException exception) {
        log.warn("401 Login rejected: invalid credentials");

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED,
                exception.getMessage()
        );

        problem.setTitle("Invalid credentials");

        return problem;
    }

    @ExceptionHandler(InvalidRefreshTokenException.class)
    public ProblemDetail handleInvalidRefreshToken(InvalidRefreshTokenException exception) {
        log.warn("401 Refresh rejected: invalid refresh token");

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED,
                exception.getMessage()
        );

        problem.setTitle("Invalid refresh token");

        return problem;
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException exception) {
        log.warn("400 Invalid request parameter: name={}, expectedType={}",
                exception.getName(),
                exception.getRequiredType() != null ? exception.getRequiredType().getSimpleName() : "unknown");

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Invalid value '" + exception.getValue() + "' for parameter '" + exception.getName() + "'"
        );

        problem.setTitle("Invalid request parameter");

        return problem;
    }

    @ExceptionHandler(PropertyReferenceException.class)
    public ProblemDetail handlePropertyReference(PropertyReferenceException exception) {
        log.warn("400 Invalid sort property: {}", exception.getPropertyName());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Invalid sort property: " + exception.getPropertyName()
        );

        problem.setTitle("Invalid sort parameter");

        return problem;
    }

    /**
     * Logs bean validation failures (field names only, never rejected values) and rethrows,
     * so Spring keeps producing the exact same 400 response as before.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidationException(MethodArgumentNotValidException exception) {
        log.warn("400 Bad Request: Validation failed");

        ProblemDetail problem = ProblemDetail.forStatus(
                HttpStatus.BAD_REQUEST
        );

        problem.setTitle("Validation failed");

        Map<String , String> errors = new HashMap<>();

        exception.getBindingResult()
                .getFieldErrors()
                .forEach(error ->
                        errors.put(
                                error.getField(),
                                error.getDefaultMessage()
                        )
                );

        problem.setProperty("errors", errors);

        return problem;
    }

    /** Malformed JSON or unknown enum value (e.g. "decision": "OK"): 400 instead of falling through to /error. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleNotReadable(HttpMessageNotReadableException exception) {
        log.warn("400 Bad Request: unreadable request body");

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "Request body is malformed or contains an invalid value"
        );

        problem.setTitle("Malformed request");

        return problem;
    }

    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<ProblemDetail> handleRateLimitExceeded(RateLimitExceededException exception) {
        log.warn("429 Too many requests: retryAfter={}s", exception.getRetryAfterSeconds());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.TOO_MANY_REQUESTS,
                exception.getMessage()
        );

        problem.setTitle("Too many requests");
        problem.setProperty("retryAfterSeconds", exception.getRetryAfterSeconds());

        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .header(HttpHeaders.RETRY_AFTER, String.valueOf(exception.getRetryAfterSeconds()))
                .body(problem);
    }

    /** Two decisions on the same commission/campaign at the same time: the row lock could not be taken. */
    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ProblemDetail handleLockFailure(PessimisticLockingFailureException exception) {
        log.warn("409 Lock failure: {}", exception.getClass().getSimpleName());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                "The resource is being modified by another request, please retry"
        );

        problem.setTitle("Concurrent modification");

        return problem;
    }

    /** Domain guard violated by the input (e.g. blank refusal reason, non-positive amount). */
    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleIllegalArgument(IllegalArgumentException exception) {
        log.warn("400 Invalid argument: {}", exception.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                exception.getMessage()
        );

        problem.setTitle("Invalid argument");

        return problem;
    }

    /** Domain state forbids the operation (e.g. releasing more than the reserved budget). */
    @ExceptionHandler(IllegalStateException.class)
    public ProblemDetail handleIllegalState(IllegalStateException exception) {
        log.warn("409 Invalid state: {}", exception.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                exception.getMessage()
        );

        problem.setTitle("Invalid state");

        return problem;
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException exception) {
        log.warn("403 Access denied: {}", exception.getMessage());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.FORBIDDEN,
                "You do not have permission to perform this action"
        );

        problem.setTitle("Forbidden");
        addRaison(problem, exception);

        return problem;
    }

    /**
     * Catch-all. Exceptions that Spring already maps to a specific HTTP status are logged and
     * rethrown untouched (same status code as before); anything else is an unexpected error,
     * logged at ERROR with its stacktrace, and answered with 500 as before.
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception exception) throws Exception {
        if (isHandledByFramework(exception)) {
            log.warn("Request rejected: {}", exception.getClass().getSimpleName());
            throw exception;
        }

        log.error("Unexpected error: {}", exception.getClass().getSimpleName(), exception);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred"
        );

        problem.setTitle("Internal server error");

        return problem;
    }

    /** Postback refusals carry their RaisonRefus; other business errors (AUCUNE) are left unchanged. */
    private static void addRaison(ProblemDetail problem, Exception exception) {
        if (exception instanceof PostbackRefusal refusal && refusal.getRaison() != RaisonRefus.AUCUNE) {
            problem.setProperty("raison", refusal.getRaison());
        }
    }

    private boolean isHandledByFramework(Exception exception) {
        return exception instanceof ErrorResponse
                || exception instanceof ServletException
                || exception instanceof HttpMessageConversionException
                || exception instanceof TypeMismatchException
                || exception instanceof BindException
                || AnnotatedElementUtils.hasAnnotation(exception.getClass(), ResponseStatus.class);
    }
}
