package com.liskovsoft.smartyoutubetv2.common.utils.qr;

import java.nio.charset.StandardCharsets;

/**
 * QR-код ссылки, посчитанный на самой приставке: одноразовый код входа не должен уходить на чужой сайт.
 * Хватает версий 1–6 с защитой уровня M, это ссылка до 106 знаков.
 */
final class QrCode {
    /** Для каждой версии: сколько блоков, байт данных в блоке, байт защиты в блоке. */
    private static final int[][] BLOCKS = {{1, 16, 10}, {1, 28, 16}, {1, 44, 26}, {2, 32, 18}, {2, 43, 24}, {4, 27, 16}};
    private static final int MASKS = 8;

    private final int mSize;
    private final boolean[][] mDark;
    /** Клетки узора, по которому телефон находит код: данные туда не пишутся. */
    private final boolean[][] mFixed;

    private QrCode(int size) {
        mSize = size;
        mDark = new boolean[size][size];
        mFixed = new boolean[size][size];
    }

    /** @return клетки кода по строкам, true — тёмная, или null, если текст слишком длинный */
    static boolean[][] encode(String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        for (int version = 1; version <= BLOCKS.length; version++) {
            int[] blocks = BLOCKS[version - 1];
            if (bytes.length + 2 <= blocks[0] * blocks[1]) {
                byte[] stream = protect(pack(bytes, blocks[0] * blocks[1]), blocks);
                return best(version, stream);
            }
        }
        return null;
    }

    /** Заголовок «байты», длина, сам текст и заполнитель. */
    private static byte[] pack(byte[] bytes, int capacity) {
        byte[] result = new byte[capacity];
        result[0] = (byte) (0x40 | bytes.length >> 4);
        result[1] = (byte) (bytes.length << 4);
        for (int i = 0; i < bytes.length; i++) {
            result[i + 1] |= (byte) ((bytes[i] & 0xFF) >> 4);
            result[i + 2] = (byte) (bytes[i] << 4);
        }
        for (int i = bytes.length + 2, filler = 0xEC; i < capacity; i++, filler ^= 0xEC ^ 0x11) {
            result[i] = (byte) filler;
        }
        return result;
    }

    /** Добавляет к каждому блоку защиту Рида — Соломона и перемешивает блоки. */
    private static byte[] protect(byte[] data, int[] blocks) {
        int count = blocks[0];
        int length = blocks[1];
        int guard = blocks[2];
        byte[] result = new byte[count * (length + guard)];
        int[] divisor = divisor(guard);
        for (int block = 0; block < count; block++) {
            int[] rest = new int[guard];
            for (int i = 0; i < length; i++) {
                int value = data[block * length + i] & 0xFF;
                result[i * count + block] = (byte) value;
                int factor = value ^ rest[0];
                System.arraycopy(rest, 1, rest, 0, guard - 1);
                rest[guard - 1] = 0;
                for (int j = 0; j < guard; j++) {
                    rest[j] ^= multiply(divisor[j], factor);
                }
            }
            for (int i = 0; i < guard; i++) {
                result[(length + i) * count + block] = (byte) rest[i];
            }
        }
        return result;
    }

    private static int[] divisor(int degree) {
        int[] result = new int[degree];
        result[degree - 1] = 1;
        for (int i = 0, root = 1; i < degree; i++, root = multiply(root, 2)) {
            for (int j = 0; j < degree; j++) {
                result[j] = multiply(result[j], root) ^ (j + 1 < degree ? result[j + 1] : 0);
            }
        }
        return result;
    }

    /** Умножение в поле из 256 чисел, на котором построена защита. */
    private static int multiply(int a, int b) {
        int result = 0;
        for (int i = 7; i >= 0; i--) {
            result = result << 1 ^ (result >>> 7) * 0x11D;
            result ^= (b >>> i & 1) * a;
        }
        return result;
    }

    /** Из восьми узоров берётся тот, где меньше сплошных пятен: его проще прочитать. */
    private static boolean[][] best(int version, byte[] stream) {
        QrCode best = null;
        int least = Integer.MAX_VALUE;
        for (int mask = 0; mask < MASKS; mask++) {
            QrCode code = new QrCode(17 + 4 * version);
            code.drawFixed(version, mask);
            code.drawData(stream, mask);
            int penalty = code.getPenalty();
            if (penalty < least) {
                least = penalty;
                best = code;
            }
        }
        return best.mDark;
    }

    private void drawFixed(int version, int mask) {
        for (int i = 0; i < mSize; i++) {
            fix(6, i, i % 2 == 0);
            fix(i, 6, i % 2 == 0);
        }
        drawEye(3, 3);
        drawEye(mSize - 4, 3);
        drawEye(3, mSize - 4);
        if (version > 1) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dx = -2; dx <= 2; dx++) {
                    fix(mSize - 7 + dx, mSize - 7 + dy, Math.max(Math.abs(dx), Math.abs(dy)) != 1);
                }
            }
        }
        drawFormat(mask);
    }

    /** Большой квадрат в углу вместе со светлой каймой. */
    private void drawEye(int x, int y) {
        for (int dy = -4; dy <= 4; dy++) {
            for (int dx = -4; dx <= 4; dx++) {
                int distance = Math.max(Math.abs(dx), Math.abs(dy));
                if (x + dx >= 0 && x + dx < mSize && y + dy >= 0 && y + dy < mSize) {
                    fix(x + dx, y + dy, distance != 2 && distance != 4);
                }
            }
        }
    }

    /** Уровень защиты и номер узора, записанные дважды. */
    private void drawFormat(int mask) {
        int rest = mask;
        for (int i = 0; i < 10; i++) {
            rest = rest << 1 ^ (rest >>> 9) * 0x537;
        }
        int bits = (mask << 10 | rest) ^ 0x5412;
        for (int i = 0; i < 15; i++) {
            boolean dark = (bits >>> i & 1) != 0;
            fix(8, i < 6 ? i : i < 8 ? i + 1 : mSize - 15 + i, dark);
            fix(i < 8 ? mSize - 1 - i : i == 8 ? 7 : 14 - i, 8, dark);
        }
        fix(8, mSize - 8, true);
    }

    private void fix(int x, int y, boolean dark) {
        mDark[y][x] = dark;
        mFixed[y][x] = true;
    }

    /** Данные идут змейкой по два столбика справа налево. */
    private void drawData(byte[] stream, int mask) {
        int index = 0;
        for (int right = mSize - 1; right >= 1; right -= 2) {
            if (right == 6) {
                right = 5;
            }
            for (int step = 0; step < mSize; step++) {
                for (int x = right; x >= right - 1; x--) {
                    boolean upward = (right + 1 & 2) == 0;
                    int y = upward ? mSize - 1 - step : step;
                    if (!mFixed[y][x]) {
                        boolean dark = index < stream.length * 8 && (stream[index >>> 3] >>> 7 - (index & 7) & 1) != 0;
                        mDark[y][x] = dark ^ isMasked(mask, x, y);
                        index++;
                    }
                }
            }
        }
    }

    private static boolean isMasked(int mask, int x, int y) {
        switch (mask) {
            case 0: return (x + y) % 2 == 0;
            case 1: return y % 2 == 0;
            case 2: return x % 3 == 0;
            case 3: return (x + y) % 3 == 0;
            case 4: return (x / 3 + y / 2) % 2 == 0;
            case 5: return x * y % 2 + x * y % 3 == 0;
            case 6: return (x * y % 2 + x * y % 3) % 2 == 0;
            default: return ((x + y) % 2 + x * y % 3) % 2 == 0;
        }
    }

    /** Длинные полосы и квадраты одного цвета мешают камере. */
    private int getPenalty() {
        int result = 0;
        for (int i = 0; i < mSize; i++) {
            int row = 0;
            int column = 0;
            for (int j = 1; j < mSize; j++) {
                row = mDark[i][j] == mDark[i][j - 1] ? row + 1 : 0;
                column = mDark[j][i] == mDark[j - 1][i] ? column + 1 : 0;
                result += (row == 4 ? 3 : row > 4 ? 1 : 0) + (column == 4 ? 3 : column > 4 ? 1 : 0);
                if (i > 0 && mDark[i][j] == mDark[i][j - 1] && mDark[i][j] == mDark[i - 1][j]
                        && mDark[i][j] == mDark[i - 1][j - 1]) {
                    result += 3;
                }
            }
        }
        return result;
    }
}
