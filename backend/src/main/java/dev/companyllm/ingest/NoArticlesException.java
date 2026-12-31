package dev.companyllm.ingest;

public class NoArticlesException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public NoArticlesException() {
		super("조항을 찾지 못했습니다. 각 조가 '제1조(목적)' 형식으로 줄 처음에 오는지 확인하세요.");
	}

}
