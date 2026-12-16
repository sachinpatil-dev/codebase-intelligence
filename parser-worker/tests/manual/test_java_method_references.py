import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService


source_code = """
class MethodReferenceTest {

    public void execute() {

        Runnable task = System.out::println;

        Function<String, String> converter = String::toUpperCase;

        Supplier<Student> creator = Student::new;
    }
}
"""

parser = CodeParsingService()
extractor = ASTExtractionService()

parsed = parser.parse_file(
    "MethodReferenceTest.java",
    source_code
)

result = extractor.extract_java_method_references(
    parsed["syntax_tree"]
)

print(json.dumps(result, indent=4))
