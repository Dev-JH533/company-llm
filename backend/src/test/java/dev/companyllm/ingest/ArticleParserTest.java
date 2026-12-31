package dev.companyllm.ingest;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ArticleParserTest {

	@Test
	void splitsByArticleAndDropsChapterHeadings() {
		List<Article> articles = ArticleParser.parse("""
				취업규칙
				제1장 총칙
				제1조(목적) 이 규칙은 근로조건을 정한다.
				제2장 휴가
				제2조의2 (특별휴가)
				① 본인 결혼: 5일
				② 제1조에 따른다.
				""");
		assertThat(articles).containsExactly(new Article("제1조", "목적", "이 규칙은 근로조건을 정한다."),
				new Article("제2조의2", "특별휴가", "① 본인 결혼: 5일\n② 제1조에 따른다."));
	}

	@Test
	void referenceAtLineStartIsNotNewArticle() {
		List<Article> articles = ArticleParser.parse("제5조(정산)\n정산은 다음과 같다.\n제3조에 따라 정한다.");
		assertThat(articles).hasSize(1);
		assertThat(articles.getFirst().content()).endsWith("제3조에 따라 정한다.");
	}

	@Test
	void wrappedReferenceWithTitleIsNotNewArticle() {
		List<Article> articles = ArticleParser
			.parse("제12조(정산)\n숙박비는\n제8조(국내출장 여비)에 따른다.\n제8조(국내출장 여비) 제2항을 적용한다.\n제13조(기타)이 규정에 없는 사항");
		assertThat(articles).extracting(Article::no).containsExactly("제12조", "제13조");
	}

	@Test
	void addendumArticlesAreDistinguished() {
		List<Article> articles = ArticleParser.parse("제1조(목적) 본문\n부칙\n제1조(시행일) 2026년 1월 1일부터 시행한다.");
		assertThat(articles).extracting(Article::no).containsExactly("제1조", "부칙 제1조");
	}

	@Test
	void longArticleIsSplitAtLineBoundaryWithoutLoss() {
		String line = "가".repeat(500);
		List<Article> articles = ArticleParser.parse("제1조(긴 조)\n" + (line + "\n").repeat(5));
		assertThat(articles).hasSize(3).allMatch((a) -> a.no().equals("제1조"));
		assertThat(articles.stream().mapToLong((a) -> a.content().chars().filter((c) -> c == '가').count()).sum())
			.isEqualTo(2500);
	}

	@Test
	void textWithoutArticlesIsRejected() {
		assertThatThrownBy(() -> ArticleParser.parse("그냥 메모")).isInstanceOf(NoArticlesException.class);
	}

}
