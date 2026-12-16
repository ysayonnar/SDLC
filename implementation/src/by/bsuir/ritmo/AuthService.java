package by.bsuir.ritmo;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.GeneralSecurityException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Local prototype. A session token identifies the owner passed to HabitService. */
public final class AuthService {
    private record Account(UUID id, byte[] salt, byte[] hash) {}
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Account> accounts = new HashMap<>();
    private final Map<String, UUID> sessions = new HashMap<>();

    private byte[] randomBytes(int length) {
        byte[] bytes = new byte[length];
        random.nextBytes(bytes);
        return bytes;
    }

    private static byte[] derive(char[] password, byte[] salt) {
        var spec = new PBEKeySpec(password, salt, 600_000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Password hashing unavailable", e);
        } finally {
            spec.clearPassword();
        }
    }

    public synchronized UUID register(String login, char[] password) {
        int length = password == null ? 0 : Character.codePointCount(password, 0, password.length);
        if (login == null || !login.matches("[A-Za-z0-9_]{3,64}") || length < 8 || length > 64)
            throw new HabitService.DomainError("INVALID_CREDENTIAL_FORMAT");
        if (accounts.containsKey(login)) throw new HabitService.DomainError("LOGIN_EXISTS");
        byte[] salt = randomBytes(16);
        var account = new Account(UUID.randomUUID(), salt, derive(password, salt));
        accounts.put(login, account);
        return account.id();
    }

    public synchronized String login(String login, char[] password) {
        Account account = accounts.get(login);
        if (account == null || password == null || password.length > 128 ||
                !MessageDigest.isEqual(account.hash(), derive(password, account.salt())))
            throw new HabitService.DomainError("INVALID_CREDENTIALS");
        String token = HexFormat.of().formatHex(randomBytes(32));
        sessions.put(token, account.id());
        return token;
    }

    public synchronized UUID owner(String token) {
        UUID id = sessions.get(token);
        if (id == null) throw new HabitService.DomainError("UNAUTHENTICATED");
        return id;
    }

    public synchronized void logout(String token) {
        sessions.remove(token);
    }
}
