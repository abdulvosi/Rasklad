package ru.rasklad.app;

/** Суммы хранятся в копейках целым числом, чтобы не терять их на дробях. */
final class Money {

    static final long INVALID = -1;

    private Money() {
    }

    /** Разбирает «1 250,50» и «1250.5». Возвращает копейки или INVALID. */
    static long parse(String text) {
        String clean = text.replaceAll("[\\s\\u00A0]", "").replace(',', '.');
        if (!clean.matches("\\d{1,9}(\\.\\d{0,2})?")) return INVALID;
        int dot = clean.indexOf('.');
        long rubles = Long.parseLong(dot < 0 ? clean : clean.substring(0, dot));
        String rest = dot < 0 ? "" : clean.substring(dot + 1);
        long kopecks = Long.parseLong((rest + "00").substring(0, 2));
        long total = rubles * 100 + kopecks;
        return total == 0 ? INVALID : total;
    }

    static String format(long kopecks) {
        return (kopecks < 0 ? "−" : "") + plain(kopecks, '\u00A0') + "\u00A0₽";
    }

    /** Вид для поля ввода: без пробелов и знака рубля. */
    static String forInput(long kopecks) {
        return plain(kopecks, '\0');
    }

    private static String plain(long kopecks, char separator) {
        long value = Math.abs(kopecks);
        StringBuilder digits = new StringBuilder(Long.toString(value / 100));
        if (separator != '\0') {
            for (int i = digits.length() - 3; i > 0; i -= 3) digits.insert(i, separator);
        }
        long rest = value % 100;
        if (rest != 0) digits.append(',').append(rest / 10).append(rest % 10);
        return digits.toString();
    }
}
