package dev.companyllm.extract;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

/** 업로드한 파일에서 규정 본문을 꺼낸다. */
public final class TextExtractor {

	private TextExtractor() {
	}

	public static ExtractedText extract(String fileName, byte[] content) {
		String name = (fileName != null) ? fileName.toLowerCase(Locale.ROOT) : "";
		if (name.endsWith(".pdf")) {
			return PdfTextExtractor.extract(content);
		}
		if (name.endsWith(".docx")) {
			return DocxTextExtractor.extract(content);
		}
		if (name.endsWith(".txt") || name.endsWith(".md")) {
			return new ExtractedText(decode(content), List.of());
		}
		throw new TextExtractionException("PDF, DOCX, TXT, MD 파일만 등록할 수 있습니다. HWP와 DOC는 PDF로 변환해 올리세요.");
	}

	private static String decode(byte[] content) {
		try {
			String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(content)).toString();
			return text.startsWith("\uFEFF") ? text.substring(1) : text;
		}
		catch (CharacterCodingException e) {
			throw new TextExtractionException("파일을 UTF-8로 저장한 뒤 다시 올리세요.", e);
		}
	}

}
