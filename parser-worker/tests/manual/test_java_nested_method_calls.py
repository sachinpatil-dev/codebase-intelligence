import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService


source_code = """
class StudentService {

    public void registerStudent() {
        repository.saveStudent("Sachin", 21);
        notification.sendEmail(user.getEmail());
        repository.findById(101).getName();
    }
}
"""

parser = CodeParsingService()
extractor = ASTExtractionService()

parsed = parser.parse_file(
    "NestedMethodCallsTest.java",
    source_code
)

result = extractor.extract_java_method_calls(
    parsed["syntax_tree"]
)

print(json.dumps(result, indent=4))
