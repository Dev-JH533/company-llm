package dev.companyllm.retrieval;

import java.time.LocalDate;

public record RetrievedChunk(long id, String documentTitle, LocalDate effectiveDate, String articleNo,
		String articleTitle, String content) {
}
