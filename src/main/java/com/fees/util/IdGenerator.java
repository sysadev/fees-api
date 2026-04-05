package com.fees.util;

import java.security.SecureRandom;
import java.time.Year;

public class IdGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final char[] HEX = "0123456789abcdef".toCharArray();

    public static String generate(String prefix) {
        byte[] bytes = new byte[12];
        RANDOM.nextBytes(bytes);
        StringBuilder sb = new StringBuilder(prefix.length() + 1 + 24);
        sb.append(prefix).append('_');
        for (byte b : bytes) {
            sb.append(HEX[(b >> 4) & 0xF]);
            sb.append(HEX[b & 0xF]);
        }
        return sb.toString();
    }

    public static String invoiceNumber() {
        int year = Year.now().getValue();
        int rand = RANDOM.nextInt(100_000);
        return String.format("INV-%d-%05d", year, rand);
    }
}
