package test;

import dao.UserDAO;
import dto.UserDTO;
import model.User;
import security.PasswordHasher;
import service.UserService;

/**
 * Unit tests for PBKDF2 password hashing, verification, registration hashing, and legacy migration.
 */
public class PasswordSecurityTestRunner {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        testSaltedHashAndVerify();
        testIncorrectAndMalformedVerify();
        testLegacyPlainTextVerify();
        testRegistrationHashesPassword();

        System.out.println("\nRESULT: " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void testSaltedHashAndVerify() {
        String h1 = PasswordHasher.hash("Secret123");
        String h2 = PasswordHasher.hash("Secret123");
        assertTrue("Hash uses pbkdf2$ prefix", PasswordHasher.isHashed(h1));
        assertTrue("Two hashes of same password use different salts", !h1.equals(h2));
        assertTrue("Verify succeeds for correct password", PasswordHasher.verify("Secret123", h1));
    }

    private static void testIncorrectAndMalformedVerify() {
        String h = PasswordHasher.hash("Secret123");
        assertTrue("Verify fails for wrong password", !PasswordHasher.verify("WrongPass1", h));
        assertTrue("Verify fails for null password", !PasswordHasher.verify(null, h));
        assertTrue("Verify fails for null stored", !PasswordHasher.verify("Secret123", null));
        assertTrue("Verify fails for malformed pbkdf2 string", !PasswordHasher.verify("Secret123", "pbkdf2$bad"));
    }

    private static void testLegacyPlainTextVerify() {
        assertTrue("Legacy plain-text is not marked as hashed", !PasswordHasher.isHashed("LegacyPass1"));
        assertTrue("Legacy plain-text verifies correctly", PasswordHasher.verify("LegacyPass1", "LegacyPass1"));
        assertTrue("Legacy plain-text rejects wrong password", !PasswordHasher.verify("OtherPass1", "LegacyPass1"));
    }

    private static void testRegistrationHashesPassword() throws Exception {
        final User[] captured = new User[1];
        UserDAO fakeDao = new UserDAO() {
            @Override
            public boolean emailExists(String email, int excludeUserId) {
                return false;
            }

            @Override
            public boolean registerUser(User user) {
                captured[0] = user;
                return true;
            }
        };
        UserService service = new UserService(fakeDao);
        service.registerUser(new UserDTO(0, "Alice", "alice@example.com", "PARTICIPANT"), "AlicePass1");

        assertTrue("Registered user password is hashed", captured[0] != null && PasswordHasher.isHashed(captured[0].getPassword()));
        assertTrue("Registered user password verifies", PasswordHasher.verify("AlicePass1", captured[0].getPassword()));
    }

    private static void assertTrue(String label, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + label);
        } else {
            failed++;
            System.out.println("[FAIL] " + label);
        }
    }
}
