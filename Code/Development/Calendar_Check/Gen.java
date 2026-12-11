import java.time.LocalDate;
import java.time.chrono.HijrahChronology;
import java.time.chrono.HijrahDate;
import java.time.temporal.ChronoField;

/** Writes the Umm al-Qura table of OpenJDK (java.time.chrono.HijrahChronology) as: year start-epoch-day month-lengths. */
public class Gen {
    public static void main(String[] args) {
        HijrahChronology c = HijrahChronology.INSTANCE;
        System.err.println("calendar type: " + c.getCalendarType() + ", valid years " + c.range(ChronoField.YEAR).getMinimum() + " to " + c.range(ChronoField.YEAR).getMaximum());
        for (int y = (int) c.range(ChronoField.YEAR).getMinimum(); y <= c.range(ChronoField.YEAR).getMaximum(); y++) {
            long start = LocalDate.from(c.date(y, 1, 1)).toEpochDay();
            StringBuilder lengths = new StringBuilder();
            for (int m = 1; m <= 12; m++) {
                HijrahDate d = c.date(y, m, 1);
                lengths.append(d.lengthOfMonth() == 30 ? '1' : '0');
            }
            System.out.println(y + " " + start + " " + lengths);
        }
    }
}
