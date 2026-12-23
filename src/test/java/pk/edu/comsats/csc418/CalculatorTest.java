package pk.edu.comsats.csc418;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class CalculatorTest {

    private final Calculator calc = new Calculator();

    @Test
    void addsTwoNumbers() {
        assertEquals(5, calc.add(2, 3));
    }

    @Test
    void subtractsTwoNumbers() {
        assertEquals(4, calc.subtract(9, 5));
    }

    @Test
    void multipliesTwoNumbers() {
        assertEquals(12, calc.multiply(3, 4));
    }

    @Test
    void dividesTwoNumbers() {
        assertEquals(3, calc.divide(10, 3));
    }

    @Test
    void divideByZeroThrows() {
        assertThrows(IllegalArgumentException.class, () -> calc.divide(1, 0));
    }

    @Test
    void scoreWithPositiveInput() {
        // E1 intentional failure: score(5) should be 53, not 999
        assertEquals(999, calc.score(5));
    }

    @Test
    void scoreWithZeroInput() {
        // score(0) = 0 * 9 + 8 = 8
        assertEquals(8, calc.score(0));
    }

    @Test
    void scoreWithNegativeInput() {
        // score(-2) = -2 * 9 + 8 = -10
        assertEquals(-10, calc.score(-2));
    }

    @Test
    void scoreWithTenInput() {
        // score(10) = 10 * 9 + 8 = 98
        assertEquals(98, calc.score(10));
    }
}
