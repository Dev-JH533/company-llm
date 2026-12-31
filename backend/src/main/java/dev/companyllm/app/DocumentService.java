package dev.companyllm.app;

import java.time.LocalDate;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import dev.companyllm.document.DocumentRepository;
import dev.companyllm.document.DocumentRepository.DocumentVersion;
import dev.companyllm.extract.ExtractedText;
import dev.companyllm.extract.TextExtractor;
import dev.companyllm.ingest.Article;
import dev.companyllm.ingest.ArticleParser;
import dev.companyllm.retrieval.Embedder;

@Service
public class DocumentService {

	private final DocumentRepository documents;

	private final Embedder embedder;

	private final TransactionTemplate transaction;

	public DocumentService(DocumentRepository documents, Embedder embedder, TransactionTemplate transaction) {
		this.documents = documents;
		this.embedder = embedder;
		this.transaction = transaction;
	}

	public Registration register(String title, LocalDate effectiveDate, String text) {
		List<Article> articles = ArticleParser.parse(text);
		// 임베딩은 오래 걸릴 수 있어 DB 연결을 잡기 전에 끝낸다
		List<String> embeddings = this.embedder
			.embed(articles.stream().map((a) -> title + " " + a.no() + "(" + a.title() + ")\n" + a.content()).toList());
		return this.transaction.execute((status) -> {
			long versionId = this.documents.insertVersion(title, effectiveDate);
			for (int i = 0; i < articles.size(); i++) {
				Article a = articles.get(i);
				this.documents.insertChunk(versionId, i, a.no(), a.title(), a.content(), embeddings.get(i));
			}
			return new Registration(versionId, articles.size());
		});
	}

	public FileRegistration registerFile(String title, LocalDate effectiveDate, String fileName, byte[] content) {
		ExtractedText extracted = TextExtractor.extract(fileName, content);
		return new FileRegistration(register(title, effectiveDate, extracted.text()), extracted.warnings());
	}

	/** 저장하지 않고 조항이 어떻게 나뉘는지 보여 준다. */
	public Preview preview(String fileName, byte[] content) {
		ExtractedText extracted = TextExtractor.extract(fileName, content);
		return new Preview(ArticleParser.parse(extracted.text()), extracted.warnings());
	}

	public List<DocumentVersion> list() {
		return this.documents.findVersions();
	}

	public record Registration(long versionId, int chunkCount) {
	}

	public record FileRegistration(Registration registration, List<String> warnings) {
	}

	public record Preview(List<Article> articles, List<String> warnings) {
	}

}
