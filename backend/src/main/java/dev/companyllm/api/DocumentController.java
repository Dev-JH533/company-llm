package dev.companyllm.api;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import dev.companyllm.app.DocumentService;
import dev.companyllm.app.DocumentService.FileRegistration;
import dev.companyllm.app.DocumentService.Preview;
import dev.companyllm.app.DocumentService.Registration;
import dev.companyllm.document.DocumentRepository.DocumentVersion;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {

	private final DocumentService documents;

	public DocumentController(DocumentService documents) {
		this.documents = documents;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	Registration register(@Valid @RequestBody RegisterRequest request) {
		return this.documents.register(request.title().strip(), request.effectiveDate(), request.text());
	}

	@PostMapping("/file")
	@ResponseStatus(HttpStatus.CREATED)
	FileRegistration registerFile(@Valid @ModelAttribute FileRequest request) throws IOException {
		return this.documents.registerFile(request.title().strip(), request.effectiveDate(),
				request.file().getOriginalFilename(), request.file().getBytes());
	}

	@PostMapping("/preview")
	Preview preview(@Valid @ModelAttribute PreviewRequest request) throws IOException {
		return this.documents.preview(request.file().getOriginalFilename(), request.file().getBytes());
	}

	@GetMapping
	List<DocumentVersion> list() {
		return this.documents.list();
	}

	record RegisterRequest(@NotBlank(message = "문서 제목을 입력하세요.") String title,
			@NotNull(message = "시행일을 입력하세요.") LocalDate effectiveDate,
			@NotBlank(message = "규정 본문을 입력하세요.") String text) {
	}

	record FileRequest(@NotBlank(message = "문서 제목을 입력하세요.") String title,
			@NotNull(message = "시행일을 입력하세요.") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate effectiveDate,
			@NotNull(message = "파일을 선택하세요.") MultipartFile file) {
	}

	record PreviewRequest(@NotNull(message = "파일을 선택하세요.") MultipartFile file) {
	}

}
