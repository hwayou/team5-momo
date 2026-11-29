package kr.ac.knu.team5.momo.community;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public final class Passwords {
    static final int ITERATIONS = 210000;

    static String salt() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    static String hash(char[] password, String salt, int iterations) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password, Base64.getDecoder().decode(salt), iterations, 256);
        try {
            byte[] bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            try { return Base64.getEncoder().encodeToString(bytes); }
            finally { Arrays.fill(bytes, (byte) 0); }
        } finally { spec.clearPassword(); }
    }

    static boolean matches(char[] password, String salt, int iterations, String expected) throws Exception {
        return MessageDigest.isEqual(Base64.getDecoder().decode(hash(password, salt, iterations)),
            Base64.getDecoder().decode(expected));
    }

    public static void validate(char[] password) {
        if (password.length < 8 || password.length > 128) {
            throw new IllegalArgumentException("비밀번호는 8~128자로 입력하세요.");
        }
    }
}
