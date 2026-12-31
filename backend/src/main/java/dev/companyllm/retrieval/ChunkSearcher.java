package dev.companyllm.retrieval;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** 현행 규정에서 벡터 검색과 키워드 검색을 함께 실행한다. */
@Component
public class ChunkSearcher {

	private static final int CANDIDATES = 20;

	/** 문서마다 시행일이 지난 버전 중 가장 최근 것만 검색한다. 시행 전 개정본을 등록해도 현행 규정이 유지된다. */
	private static final String CURRENT = """
			with current_versions as (
				select distinct on (document_id) id, document_id, effective_date
				from document_versions
				where effective_date <= :today
				order by document_id, effective_date desc, id desc
			)
			""";

	private final JdbcClient jdbc;

	private final Embedder embedder;

	public ChunkSearcher(JdbcClient jdbc, Embedder embedder) {
		this.jdbc = jdbc;
		this.embedder = embedder;
	}

	public List<RetrievedChunk> search(String question, int limit) {
		LocalDate today = LocalDate.now();
		String embedding = this.embedder.embed(List.of(question)).getFirst();
		List<Long> byVector = this.jdbc.sql(CURRENT + """
				select c.id from chunks c join current_versions v on v.id = c.version_id
				order by c.embedding <=> cast(:embedding as vector), c.id limit :limit
				""")
			.param("today", today)
			.param("embedding", embedding)
			.param("limit", CANDIDATES)
			.query(Long.class)
			.list();
		List<Long> byKeyword = this.jdbc
			.sql(CURRENT
					+ """
							select id from (
								select c.id, word_similarity(:question, d.title || ' ' || c.article_title || ' ' || c.content) as score
								from chunks c
								join current_versions v on v.id = c.version_id
								join documents d on d.id = v.document_id
							) scored
							where score > 0 order by score desc, id limit :limit
							""")
			.param("today", today)
			.param("question", question)
			.param("limit", CANDIDATES)
			.query(Long.class)
			.list();
		List<Long> ids = ResultMerger.merge(limit, byVector, byKeyword);
		if (ids.isEmpty()) {
			return List.of();
		}
		Map<Long, RetrievedChunk> chunks = this.jdbc.sql("""
				select c.id, d.title as document_title, v.effective_date, c.article_no, c.article_title, c.content
				from chunks c
				join document_versions v on v.id = c.version_id
				join documents d on d.id = v.document_id
				where c.id in (:ids)
				""")
			.param("ids", ids)
			// list()로 모두 읽어야 DB 연결이 반납된다. JdbcClient의 stream()은 직접 닫아야 한다
			.query(RetrievedChunk.class)
			.list()
			.stream()
			.collect(Collectors.toMap(RetrievedChunk::id, Function.identity()));
		return ids.stream().map(chunks::get).toList();
	}

}
