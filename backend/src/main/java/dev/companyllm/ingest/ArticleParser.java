package dev.companyllm.ingest;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 규정 본문을 조 단위로 나눈다. */
public final class ArticleParser {

	/** 이보다 긴 조는 항(줄) 경계에서 나눈다. */
	static final int MAX_LENGTH = 1200;

	/**
	 * 본문 속 "제10조에 따라"를 새 조로 보지 않도록 괄호 제목이 있는 줄만 조의 시작으로 본다. 제목 바로 뒤에 조사나 항 번호가 오면 인용으로
	 * 본다.
	 */
	private static final Pattern ARTICLE = Pattern.compile(
			"^(?:#+\\s*)?제\\s*(\\d+)\\s*조(?:\\s*의\\s*(\\d+))?\\s*[(\\[]([^)\\]]+)[)\\]](?!에|의|를|을|와|과|및|부터|까지|\\s*제\\s*\\d+\\s*항)\\s*(.*)$");

	private static final Pattern CHAPTER = Pattern.compile("^(?:#+\\s*)?제\\s*\\d+\\s*[장절](?:\\s.*)?$");

	private static final Pattern ADDENDUM = Pattern.compile("^(?:#+\\s*)?부\\s*칙(?:\\s*[(<\\[].*)?$");

	private ArticleParser() {
	}

	public static List<Article> parse(String text) {
		List<Article> articles = new ArrayList<>();
		String prefix = "";
		String no = null;
		String title = null;
		List<String> body = new ArrayList<>();
		for (String raw : text.lines().toList()) {
			String line = raw.strip();
			Matcher matcher = ARTICLE.matcher(line);
			boolean addendum = ADDENDUM.matcher(line).matches();
			if (matcher.matches()) {
				flush(articles, no, title, body);
				no = prefix + "제" + matcher.group(1) + "조" + (matcher.group(2) != null ? "의" + matcher.group(2) : "");
				title = matcher.group(3).strip();
				if (!matcher.group(4).isBlank()) {
					body.add(matcher.group(4).strip());
				}
			}
			else if (addendum || CHAPTER.matcher(line).matches()) {
				flush(articles, no, title, body);
				no = null;
				if (addendum) {
					prefix = "부칙 ";
				}
			}
			else if (no != null && !line.isEmpty()) {
				body.add(line);
			}
		}
		flush(articles, no, title, body);
		if (articles.isEmpty()) {
			throw new NoArticlesException();
		}
		return articles;
	}

	private static void flush(List<Article> articles, String no, String title, List<String> body) {
		if (no != null && !body.isEmpty()) {
			StringBuilder part = new StringBuilder();
			for (String line : body) {
				if (!part.isEmpty() && part.length() + line.length() > MAX_LENGTH) {
					articles.add(new Article(no, title, part.toString()));
					part.setLength(0);
				}
				part.append(part.isEmpty() ? "" : "\n").append(line);
			}
			articles.add(new Article(no, title, part.toString()));
		}
		body.clear();
	}

}
