package dev.companyllm;

import java.util.Arrays;
import java.util.List;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.library.GeneralCodingRules;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Controller;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

/** 패키지 경계와 백엔드 작성 규칙. 규칙의 이유는 .claude/rules/backend.md를 본다. */
@AnalyzeClasses(packages = "dev.companyllm", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

	private static final List<String> MODULES = List.of("document", "extract", "ingest", "retrieval");

	@ArchTest
	static final ArchRule documentIsIndependent = independentModule("document");

	@ArchTest
	static final ArchRule extractIsIndependent = independentModule("extract");

	@ArchTest
	static final ArchRule ingestIsIndependent = independentModule("ingest");

	@ArchTest
	static final ArchRule retrievalIsIndependent = independentModule("retrieval");

	@ArchTest
	static final ArchRule apiGoesThroughApp = noClasses().that()
		.resideInAPackage("dev.companyllm.api..")
		.should()
		.dependOnClassesThat()
		.areAnnotatedWith(Component.class)
		.because("컨트롤러는 app 서비스를 거쳐야 한다. 다른 패키지에서는 결과 record와 예외만 참조한다");

	@ArchTest
	static final ArchRule apiDoesNotAccessDatabase = noClasses().that()
		.resideInAPackage("dev.companyllm.api..")
		.should()
		.dependOnClassesThat()
		.resideInAnyPackage("org.springframework.jdbc..", "java.sql..", "javax.sql..")
		.because("컨트롤러는 DB에 직접 접근하지 않는다");

	@ArchTest
	static final ArchRule transactionsOnlyInApp = noClasses().that()
		.resideOutsideOfPackage("dev.companyllm.app..")
		.should()
		.dependOnClassesThat()
		.resideInAnyPackage("org.springframework.transaction..", "jakarta.transaction..")
		.because("트랜잭션 범위는 app 서비스에서만 정한다");

	@ArchTest
	static final ArchRule webAnnotationsOnlyInApi = classes().that()
		.areAnnotatedWith(RestController.class)
		.or()
		.areAnnotatedWith(Controller.class)
		.or()
		.areAnnotatedWith(RestControllerAdvice.class)
		.or()
		.areAnnotatedWith(ControllerAdvice.class)
		.should()
		.resideInAPackage("dev.companyllm.api..")
		.because("HTTP 입출력은 api 패키지에만 둔다");

	@ArchTest
	static final ArchRule exceptionHandlersOnlyInAdvice = methods().that()
		.areAnnotatedWith(ExceptionHandler.class)
		.should()
		.beDeclaredInClassesThat()
		.areAnnotatedWith(RestControllerAdvice.class)
		.because("예외를 HTTP 응답으로 바꾸는 일은 ApiExceptionHandler에서만 한다");

	@ArchTest
	static final ArchRule noResponseStatusException = noClasses().should()
		.dependOnClassesThat()
		.areAssignableTo(ResponseStatusException.class)
		.because("HTTP 상태는 ApiExceptionHandler에서만 정한다");

	@ArchTest
	static final ArchRule exceptionsAreUnchecked = classes().that()
		.areAssignableTo(Exception.class)
		.should()
		.beAssignableTo(RuntimeException.class)
		.because("프로젝트 예외는 RuntimeException을 상속한다");

	@ArchTest
	static final ArchRule servicesOnlyInApp = classes().that()
		.areAnnotatedWith(Service.class)
		.should()
		.resideInAPackage("dev.companyllm.app..")
		.andShould()
		.haveSimpleNameEndingWith("Service")
		.because("@Service는 app에만 쓰고 다른 패키지의 빈은 @Component를 쓴다");

	@ArchTest
	static final ArchRule noFieldInjection = GeneralCodingRules.NO_CLASSES_SHOULD_USE_FIELD_INJECTION
		.because("의존성은 생성자로 받는다");

	@ArchTest
	static final ArchRule noImplSuffix = noClasses().should()
		.haveSimpleNameEndingWith("Impl")
		.because("구현이 하나뿐인 인터페이스를 만들지 않는다");

	private static ArchRule independentModule(String module) {
		String[] others = MODULES.stream()
			.filter((other) -> !other.equals(module))
			.map((other) -> "dev.companyllm." + other + "..")
			.toArray(String[]::new);
		String[] forbidden = Arrays.copyOf(others, others.length + 2);
		forbidden[others.length] = "dev.companyllm.app..";
		forbidden[others.length + 1] = "dev.companyllm.api..";
		return noClasses().that()
			.resideInAPackage("dev.companyllm." + module + "..")
			.should()
			.dependOnClassesThat()
			.resideInAnyPackage(forbidden)
			.because("모듈은 서로를 모르고 app이 연결한다");
	}

}
