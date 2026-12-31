package dev.companyllm.extract;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.junit.jupiter.api.Test;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STMerge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TextExtractorTest {

	private static final Path SAMPLES = Path.of("../sample-docs");

	@Test
	void docxTableRowsCarryColumnTitles() throws IOException {
		String text = extractSample("출장여비규정.docx").text();
		assertThat(text).contains("- 직급: 팀장 / 숙박비 한도(1박): 130,000원 / 일비(1일): 35,000원 / 식비(1일): 40,000원");
	}

	@Test
	void verticallyMergedCellRepeatsValue() throws IOException {
		try (XWPFDocument document = new XWPFDocument()) {
			XWPFTable table = document.createTable(3, 2);
			String[][] values = { { "구분", "금액" }, { "해외", "100" }, { "", "200" } };
			for (int row = 0; row < 3; row++) {
				for (int column = 0; column < 2; column++) {
					table.getRow(row).getCell(column).setText(values[row][column]);
				}
			}
			table.getRow(1).getCell(0).getCTTc().addNewTcPr().addNewVMerge().setVal(STMerge.RESTART);
			table.getRow(2).getCell(0).getCTTc().addNewTcPr().addNewVMerge();
			assertThat(TextExtractor.extract("a.docx", bytes(document)).text()).contains("- 구분: 해외 / 금액: 200");
		}
	}

	@Test
	void pdfKeepsKoreanTextAndArticleLines() throws IOException {
		assertThat(extractSample("개인경비규정.pdf").text()).containsPattern("(?m)^제5조\\(개인경비 청구\\)");
	}

	@Test
	void pdfWithoutTextAsksForOcr() throws IOException {
		try (PDDocument document = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
			document.addPage(new PDPage());
			document.save(out);
			assertThatThrownBy(() -> TextExtractor.extract("scan.pdf", out.toByteArray()))
				.isInstanceOf(TextExtractionException.class)
				.hasMessageContaining("OCR");
		}
	}

	@Test
	void unsupportedAndBrokenFilesAreRejected() {
		byte[] content = { 1, 2, 3 };
		for (String name : new String[] { "a.hwp", "a.docx", "a.pdf" }) {
			assertThatThrownBy(() -> TextExtractor.extract(name, content)).isInstanceOf(TextExtractionException.class);
		}
	}

	private static ExtractedText extractSample(String name) throws IOException {
		return TextExtractor.extract(name, Files.readAllBytes(SAMPLES.resolve(name)));
	}

	private static byte[] bytes(XWPFDocument document) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		document.write(out);
		return out.toByteArray();
	}

}
