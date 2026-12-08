package com.aivle.bookapp.utils.validation;

import java.text.Normalizer;
import java.util.regex.Pattern;

/**
 * 문자열 검사 로직 모음.
 *
 * Spring, Jakarta 의존 없이 순수 Java 로만 작성해서
 * 프레임워크 없이도 실행해 확인할 수 있게 둔다.
 * 각 Validator 는 이 클래스를 부르기만 한다.
 */
public final class TextRules {

    private TextRules() {}

    /** 결합 문자(\p{M})가 max 개를 넘게 연달아 붙어 있으면 true. NFC 정규화 후 센다. */
    public static boolean hasTooManyMarks(String s, int max) {
        String nfc = Normalizer.normalize(s, Normalizer.Form.NFC);
        return Pattern.compile("\\p{M}{" + (max + 1) + ",}").matcher(nfc).find();
    }

    /**
     * 보이지 않는 문자가 섞여 있으면 true.
     *
     * - 제어 문자(Cc) : allowNewlines 면 \n, \r, \t 만 허용
     * - 서식 문자(Cf) : 폭 없는 공백(U+200B), 방향 바꾸기(U+202E) 등
     *   allowZwj 면 이모지 묶음용 U+200D 만 허용
     */
    public static boolean hasInvisible(String s, boolean allowNewlines, boolean allowZwj) {
        return s.codePoints().anyMatch(cp -> {
            int type = Character.getType(cp);
            if (type == Character.CONTROL) {
                return !(allowNewlines && (cp == '\n' || cp == '\r' || cp == '\t'));
            }
            if (type == Character.FORMAT) {
                return !(allowZwj && cp == 0x200D);
            }
            return false;
        });
    }

    /** 공백류와 서식 문자를 모두 빼고 나면 아무것도 안 남으면 true. */
    public static boolean isVisuallyBlank(String s) {
        return s.codePoints().allMatch(cp ->
                Character.isWhitespace(cp)
                || Character.isSpaceChar(cp)                 // U+00A0, U+3000 등
                || Character.getType(cp) == Character.FORMAT // U+200B 등
        );
    }
}
