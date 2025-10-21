package swm.test.reading;

import org.junit.jupiter.api.Test;

import swm.reading.Reading;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ReadingTest {

    @Test
    void testPrintDateOfReadingWhenDateIsNull() {
        Reading reading = new Reading();
        reading.setDateOfReading(null);

        String result = reading.printDateOfReading();
        assertNull(result, "Expected null when dateOfReading is null");
    }

    @Test
    void testPrintDateOfReadingWhenDateIsSet() {
        Reading reading = new Reading();
        LocalDate date = LocalDate.of(2025, 10, 21);
        reading.setDateOfReading(date);

        String result = reading.printDateOfReading();
        assertEquals("2025-10-21", result, "Expected dateOfReading.toString()");
    }
}
