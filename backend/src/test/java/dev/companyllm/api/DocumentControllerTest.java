package dev.companyllm.api;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import dev.companyllm.app.DocumentService;
import dev.companyllm.app.DocumentService.FileRegistration;
import dev.companyllm.app.DocumentService.Registration;
import dev.companyllm.extract.TextExtractionException;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DocumentController.class)
class DocumentControllerTest {

	private static final byte[] CONTENT = { 1 };

	private static final MockMultipartFile FILE = new MockMultipartFile("file", "a.pdf", "application/pdf", CONTENT);

	@Autowired
	MockMvc mvc;

	@MockitoBean
	DocumentService documents;

	@Test
	void uploadReturnsWarnings() throws Exception {
		given(this.documents.registerFile("여비", LocalDate.of(2026, 3, 1), "a.pdf", CONTENT))
			.willReturn(new FileRegistration(new Registration(1, 2), List.of("표 확인")));
		this.mvc.perform(
				multipart("/api/documents/file").file(FILE).param("title", "여비").param("effectiveDate", "2026-03-01"))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.registration.chunkCount").value(2))
			.andExpect(jsonPath("$.warnings[0]").value("표 확인"));
	}

	@Test
	void missingFileIs400() throws Exception {
		this.mvc.perform(multipart("/api/documents/preview"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("파일을 선택하세요."));
	}

	@Test
	void malformedDateIs400() throws Exception {
		this.mvc.perform(multipart("/api/documents/file").file(FILE).param("title", "여비").param("effectiveDate", "3월"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("입력 형식이 올바르지 않습니다: effectiveDate"));
	}

	@Test
	void unreadableFileIs422() throws Exception {
		given(this.documents.preview("a.pdf", CONTENT)).willThrow(new TextExtractionException("읽지 못했습니다."));
		this.mvc.perform(multipart("/api/documents/preview").file(FILE))
			.andExpect(status().isUnprocessableContent())
			.andExpect(jsonPath("$.detail").value("읽지 못했습니다."));
	}

}
