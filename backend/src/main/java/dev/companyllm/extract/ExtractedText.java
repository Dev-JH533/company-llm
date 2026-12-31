package dev.companyllm.extract;

import java.util.List;

/** warnings는 원본과 다를 수 있어 관리자가 확인해야 하는 내용이다. */
public record ExtractedText(String text, List<String> warnings) {
}
