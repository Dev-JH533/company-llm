package dev.companyllm.extract;

public class TextExtractionException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public TextExtractionException(String message) {
		super(message);
	}

	public TextExtractionException(String message, Throwable cause) {
		super(message, cause);
	}

}
