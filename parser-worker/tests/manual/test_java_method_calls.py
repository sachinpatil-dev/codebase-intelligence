import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService


source_code = """
class StudentService {

    public void registerStudent() {
        StudentRepository repository = new StudentRepository();
        repository.save();
        NotificationService.sendEmail();
    }
}
"""

parser = CodeParsingService()
extractor = ASTExtractionService()

parsed = parser.parse_file(
    "MethodCallsTest.java",
    source_code
)

result = extractor.extract_java_method_calls(
    parsed["syntax_tree"]
)

print(json.dumps(result, indent=4))
