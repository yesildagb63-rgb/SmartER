
public final class TcKimlikValidator {

    private TcKimlikValidator() {
    }

    public static boolean isValid(String tc) {

        if (tc == null || !tc.matches("[1-9][0-9]{10}")) {
            return false;
        }

        int[] digits = new int[11];

        for (int i = 0; i < 11; i++) {
            digits[i] = tc.charAt(i) - '0';
        }

        int oddSum =
            digits[0] +
            digits[2] +
            digits[4] +
            digits[6] +
            digits[8];

        int evenSum =
            digits[1] +
            digits[3] +
            digits[5] +
            digits[7];

        int tenthDigit = Math.floorMod(
            oddSum * 7 - evenSum, 10
        );

        if (digits[9] != tenthDigit) {
            return false;
        }

        int total = 0;

        for (int i = 0; i < 10; i++) {
            total += digits[i];
        }

        return digits[10] == total % 10;
    }
}
