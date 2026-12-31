package dev.companyllm.document;

import java.time.LocalDate;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class DocumentRepository {

	private final JdbcClient jdbc;

	public DocumentRepository(JdbcClient jdbc) {
		this.jdbc = jdbc;
	}

	/** 같은 제목의 문서가 있으면 개정본으로 추가한다. */
	public long insertVersion(String title, LocalDate effectiveDate) {
		long documentId = this.jdbc.sql("""
				insert into documents (title) values (:title)
				on conflict (title) do update set title = excluded.title
				returning id
				""").param("title", title).query(Long.class).single();
		return this.jdbc.sql("""
				insert into document_versions (document_id, effective_date) values (:documentId, :effectiveDate)
				returning id
				""").param("documentId", documentId).param("effectiveDate", effectiveDate).query(Long.class).single();
	}

	public void insertChunk(long versionId, int ordinal, String articleNo, String articleTitle, String content,
			String embedding) {
		this.jdbc.sql("""
				insert into chunks (version_id, ordinal, article_no, article_title, content, embedding)
				values (:versionId, :ordinal, :articleNo, :articleTitle, :content, cast(:embedding as vector))
				""")
			.param("versionId", versionId)
			.param("ordinal", ordinal)
			.param("articleNo", articleNo)
			.param("articleTitle", articleTitle)
			.param("content", content)
			.param("embedding", embedding)
			.update();
	}

	public List<DocumentVersion> findVersions() {
		return this.jdbc.sql("""
				select v.id as version_id, d.title, v.effective_date, count(c.id) as chunk_count
				from documents d
				join document_versions v on v.document_id = d.id
				left join chunks c on c.version_id = v.id
				group by v.id, d.title
				order by d.title, v.effective_date desc, v.id desc
				""").query(DocumentVersion.class).list();
	}

	public record DocumentVersion(long versionId, String title, LocalDate effectiveDate, int chunkCount) {
	}

}
