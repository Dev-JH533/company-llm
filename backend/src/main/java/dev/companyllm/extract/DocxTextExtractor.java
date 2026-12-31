package dev.companyllm.extract;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.apache.poi.ooxml.POIXMLException;
import org.apache.poi.openxml4j.exceptions.OpenXML4JRuntimeException;
import org.apache.poi.xwpf.usermodel.IBodyElement;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTTcPr;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.STMerge;

/** 표는 행마다 열 제목을 붙여 '직급: 팀장 / 숙박비 한도: 130,000원'처럼 쓴다. 조각으로 나뉘어도 값의 뜻이 남는다. */
final class DocxTextExtractor {

	private DocxTextExtractor() {
	}

	static ExtractedText extract(byte[] content) {
		try (XWPFDocument document = new XWPFDocument(new ByteArrayInputStream(content))) {
			List<String> lines = new ArrayList<>();
			boolean autoNumbered = false;
			for (IBodyElement element : document.getBodyElements()) {
				if (element instanceof XWPFParagraph paragraph) {
					String text = paragraph.getText().strip();
					String numbering = paragraph.getNumLevelText();
					autoNumbered |= !text.isEmpty() && numbering != null && numbering.contains("%");
					lines.add(text);
				}
				else if (element instanceof XWPFTable table) {
					lines.addAll(tableLines(table));
				}
			}
			String text = String.join("\n", lines);
			if (text.isBlank()) {
				throw new TextExtractionException("DOCX에 글자가 없습니다.");
			}
			return new ExtractedText(text, autoNumbered
					? List.of("Word 자동 번호는 추출되지 않습니다. 조와 항 번호가 빠졌는지 확인하고, 빠졌다면 PDF로 저장해 올리세요.") : List.of());
		}
		catch (IOException | POIXMLException | OpenXML4JRuntimeException | IllegalArgumentException e) {
			throw new TextExtractionException("DOCX를 읽지 못했습니다. 암호가 걸렸거나 손상된 파일인지 확인하세요.", e);
		}
	}

	private static List<String> tableLines(XWPFTable table) {
		List<SortedMap<Integer, String>> rows = new ArrayList<>();
		for (XWPFTableRow row : table.getRows()) {
			rows.add(cells(row, rows.isEmpty() ? new TreeMap<>() : rows.getLast()));
		}
		if (rows.size() < 2 || rows.getFirst().size() < 2) {
			return rows.stream().map((row) -> String.join(" / ", row.values())).toList();
		}
		SortedMap<Integer, String> header = rows.getFirst();
		return rows.stream()
			.skip(1)
			.map((row) -> "- " + row.entrySet()
				.stream()
				.filter((cell) -> !cell.getValue().isEmpty())
				.map((cell) -> label(header, cell.getKey()) + cell.getValue())
				.collect(Collectors.joining(" / ")))
			.filter((line) -> line.length() > 2)
			.toList();
	}

	/** 열 위치별 글자. 세로로 합친 칸은 위 행의 값을 이어받는다. */
	private static SortedMap<Integer, String> cells(XWPFTableRow row, SortedMap<Integer, String> above) {
		SortedMap<Integer, String> cells = new TreeMap<>();
		int column = 0;
		for (XWPFTableCell cell : row.getTableCells()) {
			CTTcPr properties = cell.getCTTc().getTcPr();
			boolean continued = properties != null && properties.isSetVMerge()
					&& properties.getVMerge().getVal() != STMerge.RESTART;
			String text = cell.getText().strip().replaceAll("\\s*\\R\\s*", " ");
			cells.put(column, continued ? above.getOrDefault(column, "") : text);
			column += (properties != null && properties.isSetGridSpan()) ? properties.getGridSpan().getVal().intValue()
					: 1;
		}
		return cells;
	}

	/** 열 제목이 여러 열에 걸쳐 합쳐졌으면 왼쪽에서 가장 가까운 제목을 쓴다. */
	private static String label(SortedMap<Integer, String> header, int column) {
		SortedMap<Integer, String> left = header.headMap(column + 1);
		String label = left.isEmpty() ? "" : left.get(left.lastKey());
		return label.isEmpty() ? "" : label + ": ";
	}

}
