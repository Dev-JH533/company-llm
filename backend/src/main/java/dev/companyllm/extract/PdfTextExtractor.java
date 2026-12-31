package dev.companyllm.extract;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.text.PDFTextStripper;

final class PdfTextExtractor {

	/** '- 3 -', '3 / 10' 같은 쪽 번호 줄 */
	private static final Pattern PAGE_NUMBER = Pattern
		.compile("(?m)^\\s*(?:-\\s*\\d+\\s*-|\\d+\\s*/\\s*\\d+)\\s*$\\R?");

	private PdfTextExtractor() {
	}

	static ExtractedText extract(byte[] content) {
		try (PDDocument document = Loader.loadPDF(content)) {
			PDFTextStripper stripper = new PDFTextStripper();
			stripper.setSortByPosition(true);
			List<Integer> emptyPages = new ArrayList<>();
			StringBuilder text = new StringBuilder();
			for (int page = 1; page <= document.getNumberOfPages(); page++) {
				stripper.setStartPage(page);
				stripper.setEndPage(page);
				String pageText = stripper.getText(document);
				if (pageText.isBlank()) {
					emptyPages.add(page);
				}
				text.append(pageText).append('\n');
			}
			if (text.toString().isBlank()) {
				throw new TextExtractionException("PDF에 글자 정보가 없습니다. 스캔한 문서라면 글자를 인식(OCR)한 PDF로 바꿔 올리세요.");
			}
			List<String> warnings = new ArrayList<>();
			warnings.add("PDF의 표는 열 제목이 값과 떨어질 수 있습니다. 표가 있으면 추출 결과를 확인하거나 DOCX로 올리세요.");
			if (!emptyPages.isEmpty()) {
				warnings.add("글자를 읽지 못한 쪽이 있습니다: " + emptyPages);
			}
			return new ExtractedText(PAGE_NUMBER.matcher(text).replaceAll(""), warnings);
		}
		catch (InvalidPasswordException e) {
			throw new TextExtractionException("암호가 걸린 PDF입니다. 암호를 해제한 뒤 올리세요.", e);
		}
		catch (IOException e) {
			throw new TextExtractionException("PDF를 읽지 못했습니다. 파일이 손상되지 않았는지 확인하세요.", e);
		}
	}

}
