package by.bsuir.ritmo;

import java.time.Clock;
import java.util.UUID;

public final class AuthChecks {
    private static void require(boolean value) {
        if (!value) throw new AssertionError();
    }

    private static void expect(String code, Runnable operation) {
        try {
            operation.run();
        } catch (HabitService.DomainError e) {
            require(code.equals(e.code()));
            return;
        }
        throw new AssertionError(code);
    }

    public static void main(String[] args) {
        var auth = new AuthService();
        var habits = new HabitService(Clock.systemUTC());
        char[] password = "example123".toCharArray();
        expect("INVALID_CREDENTIAL_FORMAT", () -> auth.register("a!", password));
        expect("INVALID_CREDENTIAL_FORMAT", () -> auth.register("alice", new char[7]));
        UUID alice = auth.register("alice", password);
        expect("LOGIN_EXISTS", () -> auth.register("alice", password));
        expect("INVALID_CREDENTIALS", () -> auth.login("alice", "incorrect".toCharArray()));
        expect("INVALID_CREDENTIALS", () -> auth.login("missing", password));
        String first = auth.login("alice", password);
        String second = auth.login("alice", password);
        require(!first.equals(second) && alice.equals(auth.owner(first)));
        var habit = habits.create(auth.owner(first), "Читать");
        auth.register("bob", password);
        String bob = auth.login("bob", password);
        expect("NOT_FOUND", () -> habits.delete(auth.owner(bob), habit));
        require(habits.snapshot(auth.owner(bob)).habits().isEmpty());
        auth.logout(first);
        expect("UNAUTHENTICATED", () -> auth.owner(first));
        require(habits.snapshot(auth.owner(second)).habits().size() == 1);
        System.out.println("PASS: registration, login, session isolation, ownership and logout");
    }
}
