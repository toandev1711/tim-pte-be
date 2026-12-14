package vn.timpte.backend.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import vn.timpte.backend.common.exception.AppException;
import vn.timpte.backend.common.exception.ErrorCode;

/** The signed-in admin of the current request, for services that record who did what. */
public final class CurrentUser {

    private CurrentUser() {
    }

    /** The admin, or 401 UNAUTHENTICATED when the request has none. */
    public static AdminPrincipal get() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getDetails() instanceof AdminPrincipal principal) return principal;
        throw new AppException(ErrorCode.UNAUTHENTICATED);
    }

    /** The admin's id, or null outside an admin request (public forms). */
    public static String idOrNull() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getDetails() instanceof AdminPrincipal principal ? principal.id() : null;
    }
}
