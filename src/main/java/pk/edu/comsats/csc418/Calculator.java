package pk.edu.comsats.csc418;

public class Calculator {

    public int add(int a, int b) {
        return a + b;
    }

    public int subtract(int a, int b) {
        return a - b;
    }

    public int multiply(int a, int b) {
        return a * b;
    }

    // Personal parameters for SP23-BSE-151 (N = 151):
    // K = (151 mod 9) + 2 = 7 + 2 = 9
    // C = 151 mod 13 = 8
    public static final int SCORE_K = 9;
    public static final int SCORE_C = 8;

    public int divide(int a, int b) {
        if (b == 0) {
            throw new IllegalArgumentException("Cannot divide by zero");
        }
        return a / b;
    }

    public int score(int x) {
        return x * SCORE_K + SCORE_C;
    }
}
