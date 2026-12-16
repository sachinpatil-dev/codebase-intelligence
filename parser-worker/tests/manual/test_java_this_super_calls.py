import json

from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService


source_code = """
class ParentService {

    public void validate() {
    }
}

class StudentService extends ParentService {

    public void registerStudent() {
        this.saveStudent();
        super.validate();
        this.sendNotification("Welcome");
    }

    public void saveStudent() {
    }

    public void sendNotification(String message) {
    }
}
"""

parser = CodeParsingService()
extractor = ASTExtractionService()

parsed = parser.parse_file(
    "ThisSuperCallsTest.java",
    source_code
)

result = extractor.extract_java_method_calls(
    parsed["syntax_tree"]
)

print(json.dumps(result, indent=4))
