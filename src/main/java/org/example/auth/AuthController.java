package org.example.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.example.auth.SessionConstants;
import org.example.auth.dto.AuthRequest;
import org.example.auth.dto.AuthResponse;
import org.example.user.entity.UserAccount;
import org.example.user.service.UserAccountService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final int NEW_USER_TICKETS = 10;

    private final UserAccountService userAccountService;

    /** BCrypt 哈希密码。原来密码明文入库 */
    private static final BCryptPasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder();

    /** BCrypt 哈希以 $2a$/$2b$/$2y$ 开头；不是这种格式的视为历史遗留的明文密码 */
    private static boolean isBcrypt(String stored) {
        return stored != null && stored.matches("^\\$2[aby]\\$\\d{2}\\$.{53}$");
    }

    @PostMapping("/register")
    public AuthResponse register(@Valid @RequestBody AuthRequest request, HttpServletRequest httpRequest) {
        HttpSession session = renewSession(httpRequest);
        userAccountService.findByUsername(request.getUsername())
                .ifPresent(existing -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "用户名已被使用");
                });

        OffsetDateTime now = OffsetDateTime.now();
        UserAccount account = new UserAccount();
        account.setUsername(request.getUsername());
        account.setPassword(PASSWORD_ENCODER.encode(request.getPassword()));
        account.setTickets(NEW_USER_TICKETS);
        account.setCreatedAt(now);
        account.setUpdatedAt(now);
        userAccountService.save(account);

        bindSession(session, account);
        return toResponse(account);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody AuthRequest request, HttpServletRequest httpRequest) {
        UserAccount user = userAccountService.findByUsername(request.getUsername())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "用户名或密码错误"));

        String stored = user.getPassword();
        boolean ok;
        if (isBcrypt(stored)) {
            ok = PASSWORD_ENCODER.matches(request.getPassword(), stored);
        } else {
            // 兼容历史明文密码：校验通过后立即升级为哈希
            ok = stored != null && stored.equals(request.getPassword());
        }
        if (!ok) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        }
        // 只更新需要的列，避免用旧对象覆盖整行（比如对局刚结算的积分）
        var update = userAccountService.lambdaUpdate()
                .eq(UserAccount::getId, user.getId())
                .set(UserAccount::getUpdatedAt, OffsetDateTime.now());
        if (!isBcrypt(stored)) {
            update.set(UserAccount::getPassword, PASSWORD_ENCODER.encode(request.getPassword()));
        }
        update.update();
        // 登录成功后更换会话ID，防止会话固定攻击
        HttpSession session = renewSession(httpRequest);
        bindSession(session, user);
        return toResponse(user);
    }

    @PostMapping("/logout")
    public void logout(HttpSession session) {
        session.invalidate();
    }

    @GetMapping("/status")
    public Map<String, Object> status(HttpSession session) {
        Long userId = (Long) session.getAttribute(SessionConstants.SESSION_USER_ID);
        Map<String, Object> result = new HashMap<>();

        if (userId == null) {
            result.put("loggedIn", false);
            return result;
        }

        UserAccount user = userAccountService.getById(userId);
        if (user == null) {
            session.invalidate();
            result.put("loggedIn", false);
            return result;
        }

        result.put("loggedIn", true);
        result.put("user", toResponse(user));
        return result;
    }

    @GetMapping("/session")
    public AuthResponse session(HttpSession session) {
        Long userId = (Long) session.getAttribute(SessionConstants.SESSION_USER_ID);
        if (userId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录");
        }
        String username = (String) session.getAttribute(SessionConstants.SESSION_USERNAME);
        UserAccount user = userAccountService.getById(userId);
        if (user == null) {
            session.invalidate();
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "未登录");
        }
        return toResponse(user);
    }

    /** 获取会话并更换会话ID（没有会话时新建） */
    private HttpSession renewSession(HttpServletRequest request) {
        HttpSession session = request.getSession(true);
        request.changeSessionId();
        return request.getSession(false);
    }

    private void bindSession(HttpSession session, UserAccount account) {
        // 只在值变更时才设置，避免触发不必要的数据库写入
        Object existingUserId = session.getAttribute(SessionConstants.SESSION_USER_ID);
        Object existingUsername = session.getAttribute(SessionConstants.SESSION_USERNAME);
        
        if (!account.getId().equals(existingUserId)) {
            session.setAttribute(SessionConstants.SESSION_USER_ID, account.getId());
        }
        if (!account.getUsername().equals(existingUsername)) {
            session.setAttribute(SessionConstants.SESSION_USERNAME, account.getUsername());
        }
    }

    private AuthResponse toResponse(UserAccount account) {
        return AuthResponse.builder()
                .userId(account.getId())
                .username(account.getUsername())
                .tickets(account.getTickets())
                .arcaneDust(account.getArcaneDust())
                .matchRating(account.getMatchRating())
                .build();
    }
}