package org.delcom.ifs25028springbootquizmaker.framework.auth;

import com.vaadin.flow.server.VaadinRequest;
import com.vaadin.flow.server.VaadinService;
import com.vaadin.flow.server.VaadinSession;
import jakarta.servlet.http.Cookie;
import org.delcom.ifs25028springbootquizmaker.domain.entity.User;
import org.delcom.ifs25028springbootquizmaker.domain.repository.IUserRepository;
import org.springframework.stereotype.Component;

/**
 * Mengelola sesi login: id user di VaadinSession + cookie bertanda tangan (quizmaker_uid)
 * untuk memulihkan sesi. LOGGED_OUT_KEY mencegah cookie lama memulihkan sesi setelah logout.
 */
@Component
public class AuthSession {

    public static final String COOKIE_NAME = "quizmaker_uid";
    private static final String USER_ID_KEY = "quizmaker.userId";
    private static final String LOGGED_OUT_KEY = "quizmaker.loggedOut";
    private static final int COOKIE_MAX_AGE_SECONDS = 8 * 60 * 60; // sama dengan timeout sesi server

    private final IUserRepository userRepository;
    private final CookieSigner cookieSigner;

    public AuthSession(IUserRepository userRepository, CookieSigner cookieSigner) {
        this.userRepository = userRepository;
        this.cookieSigner = cookieSigner;
    }

    public void login(User user) {
        VaadinSession session = VaadinSession.getCurrent();
        session.setAttribute(USER_ID_KEY, user.getId());
        session.setAttribute(LOGGED_OUT_KEY, null); // null = hapus atribut
        writeCookie(cookieSigner.sign(user.getId()), COOKIE_MAX_AGE_SECONDS);
    }

    public void logout() {
        VaadinSession session = VaadinSession.getCurrent();
        session.setAttribute(USER_ID_KEY, null);
        session.setAttribute(LOGGED_OUT_KEY, Boolean.TRUE);
        writeCookie("", 0);
    }

    /** User yang sedang login, atau null. Setelah refresh/restart sesi dipulihkan dari cookie. */
    public User currentUser() {
        VaadinSession session = VaadinSession.getCurrent();
        if (session == null || Boolean.TRUE.equals(session.getAttribute(LOGGED_OUT_KEY))) {
            return null;
        }
        Integer userId = (Integer) session.getAttribute(USER_ID_KEY);
        if (userId == null) {
            userId = userIdFromCookie();
            if (userId == null) {
                return null;
            }
            session.setAttribute(USER_ID_KEY, userId);
        }
        return userRepository.findById(userId).orElse(null);
    }

    private Integer userIdFromCookie() {
        VaadinRequest request = VaadinService.getCurrentRequest();
        if (request == null || request.getCookies() == null) {
            return null;
        }
        for (Cookie cookie : request.getCookies()) {
            if (COOKIE_NAME.equals(cookie.getName())) {
                return cookieSigner.verify(cookie.getValue()).orElse(null);
            }
        }
        return null;
    }

    private void writeCookie(String value, int maxAgeSeconds) {
        Cookie cookie = new Cookie(COOKIE_NAME, value);
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(maxAgeSeconds);
        cookie.setAttribute("SameSite", "Lax");
        VaadinService.getCurrentResponse().addCookie(cookie);
    }
}